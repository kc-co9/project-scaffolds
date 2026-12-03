package ${package}.model.dto;

import java.time.Instant;

/** Transport-shaped persistence result for the mapping example. */
public record DemoRecordDto(
        Long id,
        String businessCode,
        Instant createTime,
        Instant updateTime,
        Long isDeleted,
        Long version) {}
