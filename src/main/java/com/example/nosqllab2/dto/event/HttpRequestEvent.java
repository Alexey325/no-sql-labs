package com.example.nosqllab2.dto.event;

import java.time.Instant;
import java.util.UUID;

public record HttpRequestEvent(UUID eventId, Instant eventAt, String component, String httpMethod,
                               String routeTemplate, int statusCode, long durationMs) {
}
