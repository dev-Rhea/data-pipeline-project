package com.project.log.service;

import com.project.model.LogEvent;
import com.project.log.entity.RawLog;
import com.project.log.repository.RawLogRepository;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LogProcessingService {

    private final RawLogRepository rawLogRepository;

    @Value("${kafka.topic.raw-log:raw-user-log}")
    private String topicName;

    public LogProcessingService(RawLogRepository rawLogRepository) {
        this.rawLogRepository = rawLogRepository;
    }

    @KafkaListener(topics = "${kafka.topic.raw-log:raw-user-log}")
    @Transactional
    public void consumeLogBatch(List<LogEvent> logEvents) {
        if(logEvents.isEmpty()) {
            return;
        }

        System.out.println("Received batch size: " + logEvents.size() + " messages from topic: " + topicName);

        List<RawLog> rawLogs = logEvents.stream()
            .filter(this::isValid)
            .map(RawLog::new)
            .collect(Collectors.toList());

        if(rawLogs.isEmpty()) {
            System.out.println("No valid log events to process in the received batch.");
            return;
        }

        try {
            rawLogRepository.saveAll(rawLogs);
            System.out.println("Successfully processed and saved " + rawLogs.size() + " log events.");
        } catch (Exception e) {
            System.err.println("Error saving log events: "+ rawLogs.size() + e.getMessage());
        }
    }

    private boolean isValid(LogEvent logEvent) {
        if(logEvent.getUserId() == null || logEvent.getEventType() == null) {
            System.out.println("Invalid log event: " + logEvent);
            return false;
        }
        return true;
    }
}
