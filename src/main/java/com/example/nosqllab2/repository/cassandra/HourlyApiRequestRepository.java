package com.example.nosqllab2.repository.cassandra;

import com.example.nosqllab2.entity.cassandra.ApiRequestLogKey;
import org.springframework.data.cassandra.repository.CassandraRepository;
import org.springframework.data.repository.NoRepositoryBean;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@NoRepositoryBean
public interface HourlyApiRequestRepository<T> extends CassandraRepository<T, ApiRequestLogKey> {

    List<T> findLatestInHour(String component, Instant hourUtc, int limit);

    List<T> findOlderInHour(String component, Instant hourUtc, Instant eventAt, UUID eventId, int limit);
}
