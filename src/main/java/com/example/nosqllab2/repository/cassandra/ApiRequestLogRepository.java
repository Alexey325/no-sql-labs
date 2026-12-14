package com.example.nosqllab2.repository.cassandra;

import com.example.nosqllab2.entity.cassandra.ApiRequestLog;
import com.example.nosqllab2.entity.cassandra.ApiRequestLogKey;
import org.springframework.data.cassandra.repository.CassandraRepository;
import org.springframework.data.cassandra.repository.Query;

import java.time.Instant;
import java.util.List;

public interface ApiRequestLogRepository extends CassandraRepository<ApiRequestLog, ApiRequestLogKey> {

    @Query("""
            SELECT * FROM api_requests_by_component_hour
            WHERE component = ?0 AND hour_utc = ?1 LIMIT ?2
            """)
    List<ApiRequestLog> findLatestInHour(String component, Instant hourUtc, int limit);
}
