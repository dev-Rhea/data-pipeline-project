package com.project.log.dto;

import java.time.LocalDate;

public record ConversionRateMetricsDto(
    LocalDate cohortDate,
    Long totalUsersInCohort,
    Long convertedUsers,
    Double conversionRate
) {
}
