package com.example.nosqllab2.service;

import com.example.nosqllab2.dto.response.ApiRequestPageDto;
import com.example.nosqllab2.entity.cassandra.ApiRequestLog;
import com.example.nosqllab2.entity.cassandra.ApiRequestSlowLog;
import com.example.nosqllab2.entity.cassandra.ApiRequestSlowLogKey;
import com.example.nosqllab2.exception.custom.InvalidCursorException;
import com.example.nosqllab2.mapper.ApiRequestLogMapper;
import com.example.nosqllab2.repository.cassandra.ApiRequestSlowLogRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
public class ApiRequestSlowLogService {

    private static final Logger log = LoggerFactory.getLogger(ApiRequestSlowLogService.class);
    private static final String CURSOR_PREFIX = "slow.";
    private static final Instant MIN_TIMESTAMP = Instant.ofEpochMilli(Long.MIN_VALUE);
    private static final Instant MAX_TIMESTAMP = Instant.ofEpochMilli(Long.MAX_VALUE);
    private static final Comparator<ApiRequestSlowLog> SLOWEST_FIRST = Comparator
            .comparingLong((ApiRequestSlowLog row) -> row.key().durationMs())
            .thenComparing(row -> row.key().eventAt())
            .reversed();

    private final ApiRequestSlowLogRepository repository;
    private final ApiRequestLogMapper mapper;
    private final ObjectMapper objectMapper;

    public ApiRequestSlowLogService(ApiRequestSlowLogRepository repository, ApiRequestLogMapper mapper,
                                    ObjectMapper objectMapper) {
        this.repository = repository;
        this.mapper = mapper;
        this.objectMapper = objectMapper;
    }

    public void save(ApiRequestLog row) {
        try {
            repository.save(mapper.toSlowLog(row));
        } catch (RuntimeException ex) {
            log.warn("Could not save slow HTTP event {}", row.key().eventId(), ex);
        }
    }

    public ApiRequestPageDto<ApiRequestSlowLog> findSlowest(String component, Instant hourUtc, int limit, String cursor) {
        boolean singleHour = hourUtc != null;
        if (singleHour && !isBucketStart(hourUtc)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "hourUtc must be the start of an hour UTC");
        }

        Instant currentHour = Instant.now().truncatedTo(ChronoUnit.HOURS);
        SlowCursor position = cursor == null ? null : decodeCursor(cursor, component, hourUtc, currentHour);
        Instant newestHour = singleHour ? hourUtc : currentHour;
        if (position != null) {
            newestHour = position.newestHourUtc();
        }
        Instant oldestHour = singleHour ? newestHour : newestHour.truncatedTo(ChronoUnit.DAYS);

        int targetSize = limit + 1;
        List<ApiRequestSlowLog> rows = new ArrayList<>();
        for (Instant hour = newestHour; !hour.isBefore(oldestHour); hour = hour.minus(1, ChronoUnit.HOURS)) {
            List<ApiRequestSlowLog> candidates = position == null
                    ? repository.findSlowestInHour(component, hour, targetSize)
                    : repository.findNextInHour(component, hour, position.durationMs(), position.eventAt(),
                            position.eventId(), targetSize);
            rows.addAll(candidates);
        }
        if (!singleHour) {
            // Equal event times belong to one bucket, so the stable sort keeps Cassandra's UUID order.
            rows.sort(SLOWEST_FIRST);
        }

        List<ApiRequestSlowLog> items = rows.subList(0, Math.min(limit, rows.size()));
        String nextCursor = null;
        if (rows.size() > limit) {
            ApiRequestSlowLogKey lastKey = items.getLast().key();
            SlowCursor next = new SlowCursor(component, singleHour, newestHour, lastKey.durationMs(),
                    lastKey.eventAt(), lastKey.eventId());
            nextCursor = CURSOR_PREFIX + Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(objectMapper.writeValueAsBytes(next));
        }
        return new ApiRequestPageDto<>(items, nextCursor);
    }

    private SlowCursor decodeCursor(String cursor, String component, Instant hourUtc, Instant currentHour) {
        if (!cursor.startsWith(CURSOR_PREFIX)) {
            throw new InvalidCursorException(cursor);
        }

        SlowCursor position;
        try {
            position = objectMapper.readerFor(SlowCursor.class)
                    .with(DeserializationFeature.FAIL_ON_TRAILING_TOKENS,
                            DeserializationFeature.FAIL_ON_MISSING_CREATOR_PROPERTIES,
                            DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES)
                    .readValue(Base64.getUrlDecoder().decode(cursor.substring(CURSOR_PREFIX.length())));
        } catch (JacksonException | IllegalArgumentException ex) {
            throw new InvalidCursorException(cursor);
        }

        boolean singleHour = hourUtc != null;
        if (position == null || !component.equals(position.component()) || position.singleHour() != singleHour
                || !isBucketStart(position.newestHourUtc()) || !isTimestamp(position.eventAt())
                || position.durationMs() < 0 || position.eventId() == null) {
            throw new InvalidCursorException(cursor);
        }

        Instant newestHour = position.newestHourUtc();
        Instant eventHour = position.eventAt().truncatedTo(ChronoUnit.HOURS);
        Instant oldestHour = singleHour ? newestHour : newestHour.truncatedTo(ChronoUnit.DAYS);
        if ((singleHour && !newestHour.equals(hourUtc)) || (!singleHour && newestHour.isAfter(currentHour))
                || eventHour.isBefore(oldestHour) || eventHour.isAfter(newestHour)) {
            throw new InvalidCursorException(cursor);
        }
        return position;
    }

    private boolean isBucketStart(Instant hour) {
        return isTimestamp(hour) && hour.equals(hour.truncatedTo(ChronoUnit.HOURS));
    }

    private boolean isTimestamp(Instant timestamp) {
        return timestamp != null && !timestamp.isBefore(MIN_TIMESTAMP) && !timestamp.isAfter(MAX_TIMESTAMP);
    }

    private record SlowCursor(String component, boolean singleHour, Instant newestHourUtc, long durationMs,
                              Instant eventAt, UUID eventId) {
    }
}
