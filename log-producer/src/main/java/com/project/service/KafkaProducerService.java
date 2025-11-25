package com.project.service;

import com.project.model.LogEvent;
import java.util.concurrent.CompletableFuture;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Service;

@Service
public class KafkaProducerService {

    private final KafkaTemplate<String, LogEvent> kafkaTemplate;
    private final String topicName;

    public KafkaProducerService(KafkaTemplate<String, LogEvent> kafkaTemplate, @Value("${kafka.topic.raw-log:raw-user-log}") String topicName) {
        this.kafkaTemplate = kafkaTemplate;
        this.topicName = topicName;
    }

    public void send(LogEvent logEvent) {
        CompletableFuture<SendResult<String, LogEvent>> future = kafkaTemplate.send(topicName, logEvent.getUserId(), logEvent);

        future.whenComplete((result, ex) -> {
            if(ex == null) {
                System.out.println("sent message = [" + logEvent.getEventId() + "] with offset = [" + result.getRecordMetadata().offset() + "]");
            }
            else {
                System.out.println("unable to send message = [" + logEvent.getEventId() + "] due to : " + ex.getMessage());
            }
        });
    }

}
