package com.project.log.dto;

import java.math.BigInteger;
import java.sql.Date;

public record DailyActivityMetricsDto(
    Date activityDate,
    BigInteger dailyActiveUsers,
    BigInteger totalEvents
    ) {
}
