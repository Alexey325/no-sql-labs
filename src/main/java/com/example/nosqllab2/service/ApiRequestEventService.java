package com.example.nosqllab2.service;

import com.example.nosqllab2.dto.event.HttpRequestEvent;
import com.example.nosqllab2.entity.cassandra.ApiRequestLog;
import com.example.nosqllab2.mapper.ApiRequestLogMapper;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

@Service
public class ApiRequestEventService {

    private static final Logger log = LoggerFactory.getLogger(ApiRequestEventService.class);
    private static final int QUEUE_CAPACITY = 1024;
    private static final int SHUTDOWN_TIMEOUT_SECONDS = 5;
    private static final long SLOW_REQUEST_THRESHOLD_MS = 300;

    private final ApiRequestLogService logService;
    private final ApiRequestErrorService errorService;
    private final ApiRequestSlowLogService slowLogService;
    private final ApiRequestLogMapper mapper;
    private final ThreadPoolExecutor writer = new ThreadPoolExecutor(
            2, 4, 30, TimeUnit.MILLISECONDS, new ArrayBlockingQueue<>(QUEUE_CAPACITY),
            task -> new Thread(task, "api-request-journal"));

    public ApiRequestEventService(ApiRequestLogService logService, ApiRequestErrorService errorService,
                                  ApiRequestSlowLogService slowLogService, ApiRequestLogMapper mapper) {
        this.logService = logService;
        this.errorService = errorService;
        this.slowLogService = slowLogService;
        this.mapper = mapper;
    }

    public void record(HttpRequestEvent event) {
        try {
            writer.execute(() -> save(event));
        } catch (RejectedExecutionException ex) {
            log.warn("Journal executor rejected HTTP event {}", event.eventId());
        }
    }

    private void save(HttpRequestEvent event) {
        ApiRequestLog row;
        try {
            row = mapper.toLog(event);
        } catch (RuntimeException ex) {
            log.warn("Could not map HTTP journal event {}", event.eventId(), ex);
            return;
        }

        logService.save(row);
        if (event.statusCode() >= 400 && event.statusCode() < 600) {
            errorService.save(row);
        }
        if (event.durationMs() >= SLOW_REQUEST_THRESHOLD_MS) {
            slowLogService.save(row);
        }
    }

    @PreDestroy
    void stopWriter() {
        writer.shutdown();
        try {
            if (!writer.awaitTermination(SHUTDOWN_TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                log.warn("Discarded {} pending HTTP journal events at shutdown", writer.shutdownNow().size());
            }
        } catch (InterruptedException ex) {
            writer.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}
