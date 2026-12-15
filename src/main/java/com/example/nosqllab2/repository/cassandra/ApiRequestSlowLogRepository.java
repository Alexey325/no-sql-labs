package com.example.nosqllab2.repository.cassandra;

import com.example.nosqllab2.entity.cassandra.ApiRequestSlowLog;
import com.example.nosqllab2.entity.cassandra.ApiRequestSlowLogKey;
import org.springframework.data.cassandra.repository.CassandraRepository;
import org.springframework.data.cassandra.repository.Consistency;
import org.springframework.data.cassandra.repository.Query;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static com.datastax.oss.driver.api.core.DefaultConsistencyLevel.ONE;

public interface ApiRequestSlowLogRepository extends CassandraRepository<ApiRequestSlowLog, ApiRequestSlowLogKey> {

    @Consistency(ONE)
    @Query("""
            SELECT * FROM api_slow_requests_by_component_hour
            WHERE component = ?0 AND hour_utc = ?1 LIMIT ?2
            """)
    List<ApiRequestSlowLog> findSlowestInHour(String component, Instant hourUtc, int limit);

    @Consistency(ONE)
    @Query("""
            SELECT * FROM api_slow_requests_by_component_hour
            WHERE component = ?0 AND hour_utc = ?1 AND (duration_ms, event_at, event_id) < (?2, ?3, ?4) LIMIT ?5
            """)
    List<ApiRequestSlowLog> findNextInHour(String component, Instant hourUtc, long durationMs, Instant eventAt,
                                        UUID eventId, int limit);
}
