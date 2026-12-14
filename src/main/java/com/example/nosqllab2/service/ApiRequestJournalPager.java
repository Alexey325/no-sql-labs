package com.example.nosqllab2.service;

import com.example.nosqllab2.dto.response.ApiRequestPageDto;
import com.example.nosqllab2.entity.cassandra.ApiRequestLogKey;
import com.example.nosqllab2.exception.custom.InvalidCursorException;
import com.example.nosqllab2.repository.cassandra.HourlyApiRequestRepository;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;

@Component
public class ApiRequestJournalPager {

    private static final int WINDOW_HOURS = 24;

    private final ObjectMapper objectMapper;

    public ApiRequestJournalPager(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    <T> ApiRequestPageDto<T> findLatest(String component, int limit, String cursor,
                                       HourlyApiRequestRepository<T> repository, Function<T, ApiRequestLogKey> keyOf,
                                       String cursorPrefix) {
        Instant currentHour = Instant.now().truncatedTo(ChronoUnit.HOURS);
        JournalCursor position = cursor == null ? null : decodeCursor(cursor, component, currentHour, cursorPrefix);
        Instant newestHour = position == null ? currentHour : position.newestHourUtc();
        Instant oldestHour = newestHour.minus(WINDOW_HOURS - 1, ChronoUnit.HOURS);
        Instant firstHour = position == null ? newestHour : position.hourUtc();

        int targetSize = limit + 1;
        List<T> rows = new ArrayList<>(targetSize);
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
            ApiRequestLogKey lastKey = keyOf.apply(rows.getLast());
            JournalCursor nextPosition = new JournalCursor(component, newestHour, lastKey.hourUtc(),
                    lastKey.eventAt(), lastKey.eventId());
            nextCursor = cursorPrefix + Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(objectMapper.writeValueAsBytes(nextPosition));
        }
        return new ApiRequestPageDto<>(rows, nextCursor);
    }

    private JournalCursor decodeCursor(String cursor, String component, Instant currentHour, String cursorPrefix) {
        if (!cursor.startsWith(cursorPrefix)) {
            throw new InvalidCursorException(cursor);
        }

        JournalCursor position;
        try {
            position = objectMapper.readerFor(JournalCursor.class).with(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
                    .readValue(Base64.getUrlDecoder().decode(cursor.substring(cursorPrefix.length())));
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

    private record JournalCursor(String component, Instant newestHourUtc, Instant hourUtc,
                                 Instant eventAt, UUID eventId) {
    }
}
