package com.example.nosqllab2.service;

import com.example.nosqllab2.dto.event.HttpRequestEvent;
import com.example.nosqllab2.dto.response.ApiRequestPageDto;
import com.example.nosqllab2.entity.cassandra.ApiRequestErrorLog;
import com.example.nosqllab2.entity.cassandra.ApiRequestLogKey;
import com.example.nosqllab2.repository.cassandra.ApiRequestErrorLogRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class ApiRequestErrorService {

    private static final Logger log = LoggerFactory.getLogger(ApiRequestErrorService.class);

    private final ApiRequestErrorLogRepository repository;
    private final ApiRequestJournalPager pager;

    public ApiRequestErrorService(ApiRequestErrorLogRepository repository, ApiRequestJournalPager pager) {
        this.repository = repository;
        this.pager = pager;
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

    public ApiRequestPageDto<ApiRequestErrorLog> findLatest(String component, int limit, String cursor) {
        // Existing error cursors have no prefix.
        return pager.findLatest(component, limit, cursor, repository, ApiRequestErrorLog::key, "");
    }
}
