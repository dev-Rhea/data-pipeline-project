package com.project.log.service;

import com.project.log.dto.ConversionRateMetricsDto;
import com.project.log.dto.DailyActivityMetricsDto;
import com.project.log.entity.FactUserActivity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AnalyticsService {

    @PersistenceContext
    private EntityManager entityManager;

    @Value("${analytics.conversion.event-type:PURCHASE}")
    private String conversionEventType;

    /**
     * 일별 DAU와 총 이벤트 수.
     *
     * JPQL DTO Projection(NEW 연산자)으로 조회 단계에서 결과 타입을 확정한다.
     * List<Map> 캐스팅이 없으므로 컴파일 타임에 타입이 검증된다.
     */
    @Transactional(readOnly = true)
    public List<DailyActivityMetricsDto> getDailyActivityMetrics() {
        String jpql = """
            SELECT new com.project.log.dto.DailyActivityMetricsDto(
                CAST(f.eventTime AS LocalDate),
                COUNT(DISTINCT f.userId),
                COUNT(f.eventId)
            )
            FROM FactUserActivity f
            GROUP BY CAST(f.eventTime AS LocalDate)
            ORDER BY CAST(f.eventTime AS LocalDate) DESC
            """;

        return entityManager.createQuery(jpql, DailyActivityMetricsDto.class).getResultList();
    }

    /**
     * 최초 접속일 기준 코호트별 7일 전환율.
     *
     * CTE와 조건부 집계는 JPQL로 표현할 수 없어 Native SQL을 사용하되,
     * @SqlResultSetMapping 의 ConstructorResult로 DTO 생성자에 직접 매핑한다.
     * createNamedQuery(name, Class)가 TypedQuery를 돌려주므로 unchecked 캐스트가 없다.
     */
    @Transactional(readOnly = true)
    public List<ConversionRateMetricsDto> getConversionRateMetrics() {
        return entityManager
            .createNamedQuery(FactUserActivity.CONVERSION_RATE_QUERY, ConversionRateMetricsDto.class)
            .setParameter("conversionEventType", conversionEventType)
            .getResultList();
    }
}
