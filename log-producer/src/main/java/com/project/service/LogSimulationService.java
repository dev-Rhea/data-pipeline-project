package com.project.service;

import com.project.model.EventType;
import com.project.model.LogEvent;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

/**
 * 사용자 행동 로그를 주기적으로 생성해 Kafka로 전송한다.
 *
 * 대용량 로그 발생 상황을 가정하기 위한 것으로,
 * log.simulation.enabled=false 로 끌 수 있다.
 */
@Service
@ConditionalOnProperty(name = "log.simulation.enabled", havingValue = "true", matchIfMissing = true)
public class LogSimulationService {

    private static final List<String> PAGE_URLS = List.of(
        "/", "/products", "/products/1024", "/cart", "/checkout", "/orders"
    );

    private final KafkaProducerService producerService;

    @Value("${log.simulation.user-pool-size:200}")
    private int userPoolSize;

    @Value("${log.simulation.events-per-tick:20}")
    private int eventsPerTick;

    public LogSimulationService(KafkaProducerService producerService) {
        this.producerService = producerService;
    }

    @Scheduled(fixedDelayString = "${log.simulation.interval-ms:1000}")
    public void emitEvents() {
        for (int i = 0; i < eventsPerTick; i++) {
            producerService.send(nextEvent());
        }
    }

    private LogEvent nextEvent() {
        ThreadLocalRandom random = ThreadLocalRandom.current();

        String userId = String.format("user-%04d", random.nextInt(userPoolSize));
        EventType eventType = pickEventType(random);
        String pageUrl = PAGE_URLS.get(random.nextInt(PAGE_URLS.size()));
        String ipAddress = String.format("10.%d.%d.%d",
            random.nextInt(256), random.nextInt(256), random.nextInt(256));

        return LogEvent.create(userId, eventType.name(), pageUrl, ipAddress, "{\"source\":\"simulator\"}");
    }

    /**
     * 실제 커머스 퍼널의 이탈을 흉내내기 위해 하위 단계일수록 낮은 확률을 부여한다.
     */
    private EventType pickEventType(ThreadLocalRandom random) {
        int roll = random.nextInt(100);

        if (roll < 10) return EventType.LOGIN;
        if (roll < 70) return EventType.VIEW_PAGE;
        if (roll < 92) return EventType.VIEW_CART;
        return EventType.PURCHASE;
    }
}
