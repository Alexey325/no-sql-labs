package com.example.nosqllab2.service;

import com.example.nosqllab2.dto.event.HttpRequestEvent;
import com.example.nosqllab2.repository.cassandra.ApiRequestErrorLog;
import com.example.nosqllab2.repository.cassandra.ApiRequestErrorLogRepository;
import com.example.nosqllab2.repository.cassandra.ApiRequestLogKey;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ApiRequestErrorService {

    private static final Logger log = LoggerFactory.getLogger(ApiRequestErrorService.class);

    private final ApiRequestErrorLogRepository repository;

    public ApiRequestErrorService(ApiRequestErrorLogRepository repository) {
        this.repository = repository;
    }

    public void save(HttpRequestEvent event, ApiRequestLogKey key) {
        ApiRequestErrorLog row = new ApiRequestErrorLog(key, event.httpMethod(), event.routeTemplate(),
                event.statusCode(), event.durationMs());
        try {
            repository.save(row);
        } catch (RuntimeException ex) {
            log.warn("Could not save HTTP error event {}", event.eventId(), ex);
        }
    }

    public List<ApiRequestErrorLog> findAll() {
        return repository.findAll();
    }
}
