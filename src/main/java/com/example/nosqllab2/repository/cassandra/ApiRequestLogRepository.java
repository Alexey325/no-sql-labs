package com.example.nosqllab2.repository.cassandra;

import com.example.nosqllab2.entity.cassandra.ApiRequestLog;
import org.springframework.data.cassandra.repository.Consistency;
import org.springframework.data.cassandra.repository.Query;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static com.datastax.oss.driver.api.core.DefaultConsistencyLevel.ONE;

public interface ApiRequestLogRepository extends HourlyApiRequestRepository<ApiRequestLog> {

    @Override
    @Consistency(ONE)
    @Query("""
            SELECT * FROM api_requests_by_component_hour
            WHERE component = ?0 AND hour_utc = ?1 LIMIT ?2
            """)
    List<ApiRequestLog> findLatestInHour(String component, Instant hourUtc, int limit);

    @Override
    @Consistency(ONE)
    @Query("""
            SELECT * FROM api_requests_by_component_hour
            WHERE component = ?0 AND hour_utc = ?1 AND (event_at, event_id) < (?2, ?3) LIMIT ?4
            """)
    List<ApiRequestLog> findOlderInHour(String component, Instant hourUtc, Instant eventAt, UUID eventId, int limit);
}
