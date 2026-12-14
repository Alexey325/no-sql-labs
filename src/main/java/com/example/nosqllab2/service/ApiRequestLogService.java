package com.example.nosqllab2.service;

import com.example.nosqllab2.repository.cassandra.ApiRequestLog;
import com.example.nosqllab2.repository.cassandra.ApiRequestLogRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class ApiRequestLogService {

    private static final Logger log = LoggerFactory.getLogger(ApiRequestLogService.class);

    private final ApiRequestLogRepository repository;

    public ApiRequestLogService(ApiRequestLogRepository repository) {
        this.repository = repository;
    }

    public void save(ApiRequestLog row) {
        try {
            repository.save(row);
        } catch (RuntimeException ex) {
            log.warn("Could not save HTTP journal event {}", row.key().eventId(), ex);
        }
    }
}
