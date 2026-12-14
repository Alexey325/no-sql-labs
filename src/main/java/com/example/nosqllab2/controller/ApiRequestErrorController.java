package com.example.nosqllab2.controller;

import com.example.nosqllab2.repository.cassandra.ApiRequestErrorLog;
import com.example.nosqllab2.service.ApiRequestErrorService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/journal/errors")
public class ApiRequestErrorController {

    private final ApiRequestErrorService errorService;

    public ApiRequestErrorController(ApiRequestErrorService errorService) {
        this.errorService = errorService;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public List<ApiRequestErrorLog> findAll() {
        return errorService.findAll();
    }
}
