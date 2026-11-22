package com.project.log.controller;

import com.project.log.dto.ConversionRateMetricsDto;
import com.project.log.dto.DailyActivityMetricsDto;
import com.project.log.service.AnalyticsService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// CORS 정책은 WebConfig 한 곳에서 전역으로 관리한다.
@RestController
@RequestMapping("/api/v2/metrics")
@RequiredArgsConstructor
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    /**
     * 일별 활성 사용자 및 총 이벤트 수
     */
    @GetMapping("/daily-activity")
    public ResponseEntity<List<DailyActivityMetricsDto>> getDailyActivity() {
        List<DailyActivityMetricsDto> metrics = analyticsService.getDailyActivityMetrics();
        return ResponseEntity.ok(metrics);
    }

    /**
     * 사용자 전환율
     */
    @GetMapping("/conversion-rate")
    public ResponseEntity<List<ConversionRateMetricsDto>> getConversionRate() {
        List<ConversionRateMetricsDto> metrics = analyticsService.getConversionRateMetrics();
        return ResponseEntity.ok(metrics);
    }
}
