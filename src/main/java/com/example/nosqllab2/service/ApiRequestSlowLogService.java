package com.example.nosqllab2.service;

import com.example.nosqllab2.entity.cassandra.ApiRequestLog;
import com.example.nosqllab2.mapper.ApiRequestLogMapper;
import com.example.nosqllab2.repository.cassandra.ApiRequestSlowLogRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class ApiRequestSlowLogService {

    private static final Logger log = LoggerFactory.getLogger(ApiRequestSlowLogService.class);

    private final ApiRequestSlowLogRepository repository;
    private final ApiRequestLogMapper mapper;

    public ApiRequestSlowLogService(ApiRequestSlowLogRepository repository, ApiRequestLogMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    public void save(ApiRequestLog row) {
        try {
            repository.save(mapper.toSlowLog(row));
        } catch (RuntimeException ex) {
            log.warn("Could not save slow HTTP event {}", row.key().eventId(), ex);
        }
    }
}
