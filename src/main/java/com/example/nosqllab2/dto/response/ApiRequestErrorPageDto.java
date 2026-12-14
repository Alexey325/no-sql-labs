package com.example.nosqllab2.dto.response;

import com.example.nosqllab2.repository.cassandra.ApiRequestErrorLog;

import java.util.List;

public record ApiRequestErrorPageDto(List<ApiRequestErrorLog> items, String nextCursor) {
}
