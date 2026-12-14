package com.example.nosqllab2.controller;

import com.example.nosqllab2.dto.response.ApiRequestPageDto;
import com.example.nosqllab2.entity.cassandra.ApiRequestSlowLog;
import com.example.nosqllab2.service.ApiRequestSlowLogService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

@RestController
@RequestMapping("/api/journal/slow-requests")
public class ApiRequestSlowLogController {

    private final ApiRequestSlowLogService slowLogService;

    public ApiRequestSlowLogController(ApiRequestSlowLogService slowLogService) {
        this.slowLogService = slowLogService;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ApiRequestPageDto<ApiRequestSlowLog> findSlowest(
            @RequestParam @NotBlank String component,
            @RequestParam(required = false) Instant hourUtc,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int limit,
            @RequestParam(required = false) String cursor
    ) {
        return slowLogService.findSlowest(component, hourUtc, limit, cursor);
    }
}
