package com.project.log.service;

import com.project.log.dto.ConversionRateMetricsDto;
import com.project.log.dto.DailyActivityMetricsDto;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AnalyticsService {

    @PersistenceContext
    private EntityManager entityManager;

    @Transactional(readOnly = true)
    public List<DailyActivityMetricsDto> getDailyActivityMetrics() {
        String jpql = """
            SELECT new com.project.log.dto.DailyActivityMetricsDto(
                FUNCTION('DATE', f.eventTime),
                COUNT(DISTINCT f.userId),
                COUNT(f.eventId)
            )
            FROM FactUserActivity f
            GROUP BY FUNCTION('DATE', f.eventTime)
            ORDER BY 1 DESC
            """;

        return entityManager.createQuery(jpql, DailyActivityMetricsDto.class).getResultList();
    }

    @Transactional(readOnly = true)
    @SuppressWarnings("unchecked")
    public List<ConversionRateMetricsDto> getConversionRateMetrics() {
        String sql = """
            SELECT
                DATE(du.first_seen_at) AS cohortDate, -- DTO: Date
                COUNT(T.user_id) AS totalUsersInCohort, -- DTO: BigDecimal (Long)
                SUM(T.converted_flag) AS convertedUsers, -- DTO: BigDecimal (Long)
                (SUM(T.converted_flag) * 100.0 / COUNT(T.user_id)) AS conversionRate -- DTO: BigDecimal (Double)
            FROM (
                SELECT
                    fua.user_id,
                    du.first_seen_at,
                    MAX(CASE
                        WHEN fua.event_type = 'VIEW_CART' AND fua.event_time <= (du.first_seen_at + INTERVAL '7 day')
                        THEN 1
                        ELSE 0
                    END) AS converted_flag
                FROM fact_user_activity fua
                JOIN dim_user du ON fua.user_id = du.user_id
                GROUP BY fua.user_id, du.first_seen_at
            ) T
            GROUP BY
                T.first_seen_at
            ORDER BY
                T.first_seen_at
            """;

        return entityManager.createNativeQuery(sql, ConversionRateMetricsDto.class).getResultList();
    }
}
