package com.example.nosqllab2.repository.cassandra;

import org.springframework.data.cassandra.repository.CassandraRepository;

public interface ApiRequestErrorLogRepository extends CassandraRepository<ApiRequestErrorLog, ApiRequestLogKey> {
}
