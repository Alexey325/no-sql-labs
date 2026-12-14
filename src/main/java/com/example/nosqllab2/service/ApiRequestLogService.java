package com.example.nosqllab2.service;

import com.example.nosqllab2.dto.response.ApiRequestPageDto;
import com.example.nosqllab2.entity.cassandra.ApiRequestLog;
import com.example.nosqllab2.repository.cassandra.ApiRequestLogRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class ApiRequestLogService {

    private static final Logger log = LoggerFactory.getLogger(ApiRequestLogService.class);

    private final ApiRequestLogRepository repository;
    private final ApiRequestJournalPager pager;

    public ApiRequestLogService(ApiRequestLogRepository repository, ApiRequestJournalPager pager) {
        this.repository = repository;
        this.pager = pager;
    }

    public void save(ApiRequestLog row) {
        try {
            repository.save(row);
        } catch (RuntimeException ex) {
            log.warn("Could not save HTTP journal event {}", row.key().eventId(), ex);
        }
    }

    public ApiRequestPageDto<ApiRequestLog> findLatest(String component, int limit, String cursor) {
        return pager.findLatest(component, limit, cursor, repository, ApiRequestLog::key, "requests.");
    }
}
