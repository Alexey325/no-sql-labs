package com.example.nosqllab2.repository.cassandra;

import org.springframework.data.cassandra.core.mapping.Column;
import org.springframework.data.cassandra.core.mapping.PrimaryKey;
import org.springframework.data.cassandra.core.mapping.Table;

@Table("api_errors_by_component_hour")
public record ApiRequestErrorLog(
        @PrimaryKey ApiRequestLogKey key,
        @Column("http_method") String httpMethod,
        @Column("route_template") String routeTemplate,
        @Column("status_code") int statusCode,
        @Column("duration_ms") long durationMs
) {
}
