package com.example.nosqllab2.repository.cassandra;

import org.springframework.data.cassandra.core.cql.Ordering;
import org.springframework.data.cassandra.core.cql.PrimaryKeyType;
import org.springframework.data.cassandra.core.mapping.PrimaryKeyClass;
import org.springframework.data.cassandra.core.mapping.PrimaryKeyColumn;

import java.io.Serializable;
import java.time.Instant;
import java.util.UUID;

@PrimaryKeyClass
public record ApiRequestLogKey(
        @PrimaryKeyColumn(name = "component", ordinal = 0, type = PrimaryKeyType.PARTITIONED) String component,
        @PrimaryKeyColumn(name = "hour_utc", ordinal = 1, type = PrimaryKeyType.PARTITIONED) Instant hourUtc,
        @PrimaryKeyColumn(name = "event_at", ordinal = 2, ordering = Ordering.DESCENDING) Instant eventAt,
        @PrimaryKeyColumn(name = "event_id", ordinal = 3, ordering = Ordering.DESCENDING) UUID eventId
) implements Serializable {
}
