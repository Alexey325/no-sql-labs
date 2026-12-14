package com.example.nosqllab2.service;

import com.example.nosqllab2.dto.event.HttpRequestEvent;
import com.example.nosqllab2.mapper.ApiRequestLogMapper;
import com.example.nosqllab2.repository.cassandra.ApiRequestLogRepository;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

@Service
public class ApiRequestJournalService {

    private static final Logger log = LoggerFactory.getLogger(ApiRequestJournalService.class);
    private static final int QUEUE_CAPACITY = 1024;
    private static final int SHUTDOWN_TIMEOUT_SECONDS = 5;

    private final ApiRequestLogRepository repository;
    private final ApiRequestLogMapper mapper;
    private final ThreadPoolExecutor writer = new ThreadPoolExecutor(
            2, 4, 30, TimeUnit.MILLISECONDS, new ArrayBlockingQueue<>(QUEUE_CAPACITY),
            task -> new Thread(task, "api-request-journal"));

    public ApiRequestJournalService(ApiRequestLogRepository repository, ApiRequestLogMapper mapper) {
        this.repository = repository;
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
        try {
            repository.save(mapper.toLog(event));
        } catch (RuntimeException ex) {
            log.warn("Could not save HTTP journal event {}", event.eventId(), ex);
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
