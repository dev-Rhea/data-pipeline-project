package com.project.log.entity;

import com.project.log.dto.ConversionRateMetricsDto;
import jakarta.persistence.Column;
import jakarta.persistence.ColumnResult;
import jakarta.persistence.ConstructorResult;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.NamedNativeQuery;
import jakarta.persistence.SqlResultSetMapping;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 사용자 활동 팩트 테이블. Airflow DAG(populate_fact_activity)가 적재한다.
 * 컬럼 구성은 dw_etl_pipeline.py 의 DDL과 일치해야 한다.
 */
@Entity
@Table(
    name = "fact_user_activity",
    indexes = {
        @Index(name = "idx_fact_user_activity_user", columnList = "user_id"),
        @Index(name = "idx_fact_user_activity_event_time", columnList = "event_time")
    }
)
@Getter
@NoArgsConstructor
@NamedNativeQuery(
    name = FactUserActivity.CONVERSION_RATE_QUERY,
    query = FactUserActivity.CONVERSION_RATE_SQL,
    resultSetMapping = FactUserActivity.CONVERSION_RATE_MAPPING
)
@SqlResultSetMapping(
    name = FactUserActivity.CONVERSION_RATE_MAPPING,
    classes = @ConstructorResult(
        targetClass = ConversionRateMetricsDto.class,
        columns = {
            @ColumnResult(name = "cohort_date", type = LocalDate.class),
            @ColumnResult(name = "total_users_in_cohort", type = Long.class),
            @ColumnResult(name = "converted_users", type = Long.class),
            @ColumnResult(name = "conversion_rate", type = Double.class)
        }
    )
)
public class FactUserActivity {

    public static final String CONVERSION_RATE_QUERY = "FactUserActivity.conversionRateMetrics";
    public static final String CONVERSION_RATE_MAPPING = "ConversionRateMetricsMapping";

    /**
     * 최초 접속일 기준 코호트별 7일 전환율.
     *
     * CTE로 사용자별 전환 여부를 먼저 집계한 뒤 코호트 날짜로 롤업한다.
     * 활동 이력이 없는 사용자도 분모에 포함되도록 LEFT JOIN을 사용한다.
     */
    static final String CONVERSION_RATE_SQL = """
        WITH user_conversion AS (
            SELECT
                du.user_id,
                du.first_seen_at,
                MAX(CASE
                    WHEN fua.event_type = :conversionEventType
                         AND fua.event_time <= du.first_seen_at + INTERVAL '7 day'
                    THEN 1
                    ELSE 0
                END) AS converted_flag
            FROM dim_user du
            LEFT JOIN fact_user_activity fua ON fua.user_id = du.user_id
            GROUP BY du.user_id, du.first_seen_at
        )
        SELECT
            CAST(first_seen_at AS DATE)      AS cohort_date,
            COUNT(user_id)                   AS total_users_in_cohort,
            COALESCE(SUM(converted_flag), 0) AS converted_users,
            CAST(
                ROUND(COALESCE(SUM(converted_flag), 0) * 100.0 / COUNT(user_id), 2)
                AS DOUBLE PRECISION
            )                                AS conversion_rate
        FROM user_conversion
        GROUP BY CAST(first_seen_at AS DATE)
        ORDER BY cohort_date DESC
        """;

    @Id
    @Column(name = "event_id", length = 100)
    private String eventId;

    @Column(name = "user_id", length = 50, nullable = false)
    private String userId;

    @Column(name = "event_type", length = 50, nullable = false)
    private String eventType;

    @Column(name = "page_url", columnDefinition = "TEXT")
    private String pageUrl;

    @Column(name = "event_time")
    private Instant eventTime;

    @Column(name = "load_time", insertable = false, updatable = false,
        columnDefinition = "TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP")
    private Instant loadTime;
}
