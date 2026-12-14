package com.example.nosqllab2.mapper;

import com.example.nosqllab2.dto.event.HttpRequestEvent;
import com.example.nosqllab2.repository.cassandra.ApiRequestLog;
import com.example.nosqllab2.repository.cassandra.ApiRequestLogKey;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

import java.time.temporal.ChronoUnit;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface ApiRequestLogMapper {

    @Mapping(target = "key", source = "event")
    ApiRequestLog toLog(HttpRequestEvent event);

    default ApiRequestLogKey toKey(HttpRequestEvent event) {
        return new ApiRequestLogKey(event.component(), event.eventAt().truncatedTo(ChronoUnit.HOURS),
                event.eventAt(), event.eventId());
    }
}
