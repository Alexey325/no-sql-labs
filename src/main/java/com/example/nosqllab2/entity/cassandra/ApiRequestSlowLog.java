package com.example.nosqllab2.entity.cassandra;

import org.springframework.data.cassandra.core.mapping.Column;
import org.springframework.data.cassandra.core.mapping.PrimaryKey;
import org.springframework.data.cassandra.core.mapping.Table;

@Table("api_slow_requests_by_component_hour")
public record ApiRequestSlowLog(
        @PrimaryKey ApiRequestSlowLogKey key,
        @Column("http_method") String httpMethod,
        @Column("route_template") String routeTemplate,
        @Column("status_code") int statusCode
) {
}
