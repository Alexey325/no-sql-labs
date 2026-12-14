package com.example.nosqllab2.service;

import com.example.nosqllab2.dto.event.HttpRequestEvent;
import com.example.nosqllab2.dto.response.ApiRequestErrorPageDto;
import com.example.nosqllab2.exception.custom.InvalidCursorException;
import com.example.nosqllab2.repository.cassandra.ApiRequestErrorLog;
import com.example.nosqllab2.repository.cassandra.ApiRequestErrorLogRepository;
import com.example.nosqllab2.repository.cassandra.ApiRequestLogKey;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.UUID;

@Service
public class ApiRequestErrorService {

    private static final Logger log = LoggerFactory.getLogger(ApiRequestErrorService.class);
    private static final int WINDOW_HOURS = 24;

    private final ApiRequestErrorLogRepository repository;
    private final ObjectMapper objectMapper;

    public ApiRequestErrorService(ApiRequestErrorLogRepository repository, ObjectMapper objectMapper) {
        this.repository = repository;
        this.objectMapper = objectMapper;
    }

    public void save(HttpRequestEvent event, ApiRequestLogKey key) {
        ApiRequestErrorLog row = new ApiRequestErrorLog(key, event.httpMethod(), event.routeTemplate(),
                event.statusCode(), event.durationMs());
        try {
            repository.save(row);
        } catch (RuntimeException ex) {
            log.warn("Could not save HTTP error event {}", event.eventId(), ex);
        }
    }

    public ApiRequestErrorPageDto findLatest(String component, int limit, String cursor) {
        Instant currentHour = Instant.now().truncatedTo(ChronoUnit.HOURS);
        ErrorCursor position = cursor == null ? null : decodeCursor(cursor, component, currentHour);
        Instant newestHour = position == null ? currentHour : position.newestHourUtc();
        Instant oldestHour = newestHour.minus(WINDOW_HOURS - 1, ChronoUnit.HOURS);
        Instant firstHour = position == null ? newestHour : position.hourUtc();

        int targetSize = limit + 1;
        List<ApiRequestErrorLog> rows = new ArrayList<>(targetSize);
        for (Instant hour = firstHour; !hour.isBefore(oldestHour) && rows.size() < targetSize;
             hour = hour.minus(1, ChronoUnit.HOURS)) {
            int remaining = targetSize - rows.size();
            if (position != null && hour.equals(position.hourUtc())) {
                rows.addAll(repository.findOlderInHour(component, hour, position.eventAt(),
                        position.eventId(), remaining));
            } else {
                rows.addAll(repository.findLatestInHour(component, hour, remaining));
            }
        }

        String nextCursor = null;
        if (rows.size() > limit) {
            rows.removeLast();
            ApiRequestLogKey lastKey = rows.getLast().key();
            ErrorCursor nextPosition = new ErrorCursor(component, newestHour, lastKey.hourUtc(),
                    lastKey.eventAt(), lastKey.eventId());
            nextCursor = Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(objectMapper.writeValueAsBytes(nextPosition));
        }
        return new ApiRequestErrorPageDto(rows, nextCursor);
    }

    private ErrorCursor decodeCursor(String cursor, String component, Instant currentHour) {
        ErrorCursor position;
        try {
            position = objectMapper.readerFor(ErrorCursor.class).with(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
                    .readValue(Base64.getUrlDecoder().decode(cursor));
        } catch (JacksonException | IllegalArgumentException ex) {
            throw new InvalidCursorException(cursor);
        }

        if (position == null || !component.equals(position.component()) || position.eventId() == null
                || position.eventAt() == null || position.hourUtc() == null || position.newestHourUtc() == null) {
            throw new InvalidCursorException(cursor);
        }

        Instant newestHour = position.newestHourUtc();
        Instant cursorHour = position.hourUtc();
        if (newestHour.isBefore(Instant.EPOCH) || newestHour.isAfter(currentHour)
                || !newestHour.equals(newestHour.truncatedTo(ChronoUnit.HOURS))
                || !cursorHour.equals(position.eventAt().truncatedTo(ChronoUnit.HOURS))
                || cursorHour.isAfter(newestHour)
                || cursorHour.isBefore(newestHour.minus(WINDOW_HOURS - 1, ChronoUnit.HOURS))) {
            throw new InvalidCursorException(cursor);
        }
        return position;
    }

    private record ErrorCursor(String component, Instant newestHourUtc, Instant hourUtc, Instant eventAt, UUID eventId) {
    }
}
