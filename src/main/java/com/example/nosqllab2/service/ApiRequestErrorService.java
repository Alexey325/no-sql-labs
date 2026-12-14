package com.example.nosqllab2.service;

import com.example.nosqllab2.dto.response.ApiRequestPageDto;
import com.example.nosqllab2.entity.cassandra.ApiRequestErrorLog;
import com.example.nosqllab2.entity.cassandra.ApiRequestLog;
import com.example.nosqllab2.mapper.ApiRequestLogMapper;
import com.example.nosqllab2.repository.cassandra.ApiRequestErrorLogRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class ApiRequestErrorService {

    private static final Logger log = LoggerFactory.getLogger(ApiRequestErrorService.class);

    private final ApiRequestErrorLogRepository repository;
    private final ApiRequestJournalPager pager;
    private final ApiRequestLogMapper mapper;

    public ApiRequestErrorService(ApiRequestErrorLogRepository repository, ApiRequestJournalPager pager,
                                  ApiRequestLogMapper mapper) {
        this.repository = repository;
        this.pager = pager;
        this.mapper = mapper;
    }

    public void save(ApiRequestLog row) {
        try {
            repository.save(mapper.toErrorLog(row));
        } catch (RuntimeException ex) {
            log.warn("Could not save HTTP error event {}", row.key().eventId(), ex);
        }
    }

    public ApiRequestPageDto<ApiRequestErrorLog> findLatest(String component, int limit, String cursor) {
        // Existing error cursors have no prefix.
        return pager.findLatest(component, limit, cursor, repository, ApiRequestErrorLog::key, "");
    }
}
