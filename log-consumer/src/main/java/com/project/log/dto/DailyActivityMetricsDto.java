package com.project.log.dto;

import java.time.LocalDate;

public record DailyActivityMetricsDto(
    LocalDate activityDate,
    Long dailyActiveUsers,
    Long totalEvents
) {
}
