package com.example.nosqllab2.entity.cassandra;

import org.springframework.data.cassandra.core.cql.Ordering;
import org.springframework.data.cassandra.core.cql.PrimaryKeyType;
import org.springframework.data.cassandra.core.mapping.PrimaryKeyClass;
import org.springframework.data.cassandra.core.mapping.PrimaryKeyColumn;

import java.io.Serializable;
import java.time.Instant;
import java.util.UUID;

@PrimaryKeyClass
public record ApiRequestSlowLogKey(
        @PrimaryKeyColumn(name = "component", ordinal = 0, type = PrimaryKeyType.PARTITIONED) String component,
        @PrimaryKeyColumn(name = "hour_utc", ordinal = 1, type = PrimaryKeyType.PARTITIONED) Instant hourUtc,
        @PrimaryKeyColumn(name = "duration_ms", ordinal = 2, ordering = Ordering.DESCENDING) long durationMs,
        @PrimaryKeyColumn(name = "event_at", ordinal = 3, ordering = Ordering.DESCENDING) Instant eventAt,
        @PrimaryKeyColumn(name = "event_id", ordinal = 4, ordering = Ordering.DESCENDING) UUID eventId
) implements Serializable {
}
