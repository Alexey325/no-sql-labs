package com.example.nosqllab2.repository.cassandra;

import com.example.nosqllab2.entity.cassandra.ApiRequestErrorLog;
import org.springframework.data.cassandra.repository.Consistency;
import org.springframework.data.cassandra.repository.Query;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static com.datastax.oss.driver.api.core.DefaultConsistencyLevel.ONE;

public interface ApiRequestErrorLogRepository extends HourlyApiRequestRepository<ApiRequestErrorLog> {

    @Override
    @Consistency(ONE)
    @Query("""
            SELECT * FROM api_errors_by_component_hour
            WHERE component = ?0 AND hour_utc = ?1 LIMIT ?2
            """)
    List<ApiRequestErrorLog> findLatestInHour(String component, Instant hourUtc, int limit);

    @Override
    @Consistency(ONE)
    @Query("""
            SELECT * FROM api_errors_by_component_hour
            WHERE component = ?0 AND hour_utc = ?1 AND (event_at, event_id) < (?2, ?3) LIMIT ?4
            """)
    List<ApiRequestErrorLog> findOlderInHour(String component, Instant hourUtc, Instant eventAt,
                                          UUID eventId, int limit);
}
