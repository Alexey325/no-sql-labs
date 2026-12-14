package com.example.nosqllab2.mapper;

import com.example.nosqllab2.dto.event.HttpRequestEvent;
import com.example.nosqllab2.entity.cassandra.ApiRequestErrorLog;
import com.example.nosqllab2.entity.cassandra.ApiRequestLog;
import com.example.nosqllab2.entity.cassandra.ApiRequestLogKey;
import com.example.nosqllab2.entity.cassandra.ApiRequestSlowLog;
import com.example.nosqllab2.entity.cassandra.ApiRequestSlowLogKey;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

import java.time.temporal.ChronoUnit;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface ApiRequestLogMapper {

    @Mapping(target = "key", source = "event")
    ApiRequestLog toLog(HttpRequestEvent event);

    ApiRequestErrorLog toErrorLog(ApiRequestLog row);

    @Mapping(target = "key", source = "row")
    ApiRequestSlowLog toSlowLog(ApiRequestLog row);

    default ApiRequestLogKey toKey(HttpRequestEvent event) {
        return new ApiRequestLogKey(event.component(), event.eventAt().truncatedTo(ChronoUnit.HOURS),
                event.eventAt(), event.eventId());
    }

    default ApiRequestSlowLogKey toSlowKey(ApiRequestLog row) {
        ApiRequestLogKey key = row.key();
        return new ApiRequestSlowLogKey(key.component(), key.hourUtc(), row.durationMs(), key.eventAt(), key.eventId());
    }
}
