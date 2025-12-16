package com.project.log.dto;

import java.math.BigDecimal;
import java.sql.Date;

public record ConversionRateMetricsDto(
    Date cohortDate,
    BigDecimal totalUserCohort,
    BigDecimal convertedUsers,
    BigDecimal conversionRate
) {
}
