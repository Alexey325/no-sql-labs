package com.example.nosqllab2.controller;

import com.example.nosqllab2.dto.response.ApiRequestPageDto;
import com.example.nosqllab2.entity.cassandra.ApiRequestErrorLog;
import com.example.nosqllab2.service.ApiRequestErrorService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/journal/errors")
public class ApiRequestErrorController {

    private final ApiRequestErrorService errorService;

    public ApiRequestErrorController(ApiRequestErrorService errorService) {
        this.errorService = errorService;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ApiRequestPageDto<ApiRequestErrorLog> findLatest(
            @RequestParam @NotBlank String component,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int limit,
            @RequestParam(required = false) String cursor
    ) {
        return errorService.findLatest(component, limit, cursor);
    }
}
