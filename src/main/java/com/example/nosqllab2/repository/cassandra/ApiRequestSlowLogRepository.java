package com.example.nosqllab2.repository.cassandra;

import com.example.nosqllab2.entity.cassandra.ApiRequestSlowLog;
import com.example.nosqllab2.entity.cassandra.ApiRequestSlowLogKey;
import org.springframework.data.cassandra.repository.CassandraRepository;

public interface ApiRequestSlowLogRepository extends CassandraRepository<ApiRequestSlowLog, ApiRequestSlowLogKey> {
}
