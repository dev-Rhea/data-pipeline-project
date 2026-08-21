package com.project.log.service;

import com.project.log.entity.RawLog;
import com.project.log.repository.RawLogRepository;
import com.project.model.LogEvent;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LogProcessingService {

    private static final Logger log = LoggerFactory.getLogger(LogProcessingService.class);

    private final RawLogRepository rawLogRepository;

    public LogProcessingService(RawLogRepository rawLogRepository) {
        this.rawLogRepository = rawLogRepository;
    }

    /**
     * Kafka에서 로그를 배치로 구독해 Landing Zone(raw_log)에 적재한다.
     *
     * Kafka는 at-least-once 이므로 같은 이벤트가 다시 올 수 있다.
     * 배치 안의 중복과 이미 적재된 eventId를 모두 걸러 멱등성을 확보한다.
     */
    @KafkaListener(topics = "${kafka.topic.raw-log:raw-user-log}")
    @Transactional
    public void consumeLogBatch(List<LogEvent> logEvents) {
        if (logEvents.isEmpty()) {
            return;
        }

        log.debug("Received batch of {} messages", logEvents.size());

        // 배치 내 중복 제거 (eventId 기준, 먼저 온 것을 유지)
        Map<String, LogEvent> distinct = new LinkedHashMap<>();
        for (LogEvent event : logEvents) {
            if (isValid(event)) {
                distinct.putIfAbsent(event.getEventId(), event);
            }
        }

        if (distinct.isEmpty()) {
            log.warn("No valid log events in batch of {}", logEvents.size());
            return;
        }

        // 이미 적재된 이벤트 제외
        Set<String> existing = rawLogRepository.findExistingEventIds(distinct.keySet());
        existing.forEach(distinct::remove);

        if (distinct.isEmpty()) {
            log.debug("All {} events in batch were already ingested", logEvents.size());
            return;
        }

        List<RawLog> rawLogs = distinct.values().stream().map(RawLog::new).toList();

        // 예외를 삼키지 않는다. 저장에 실패하면 오프셋을 커밋하지 않고 Kafka가 재전송하게 둔다.
        rawLogRepository.saveAll(rawLogs);

        log.info("Ingested {} log events (batch={}, duplicates={})",
            rawLogs.size(), logEvents.size(), logEvents.size() - rawLogs.size());
    }

    private boolean isValid(LogEvent logEvent) {
        if (logEvent.getEventId() == null || logEvent.getUserId() == null || logEvent.getEventType() == null) {
            log.warn("Dropping invalid log event: eventId={}, userId={}, eventType={}",
                logEvent.getEventId(), logEvent.getUserId(), logEvent.getEventType());
            return false;
        }
        return true;
    }
}
