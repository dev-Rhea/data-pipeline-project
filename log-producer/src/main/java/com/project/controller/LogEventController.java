package com.project.controller;

import com.project.model.LogEvent;
import com.project.service.KafkaProducerService;
import lombok.extern.java.Log;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/log")
public class LogEventController {

    private final KafkaProducerService producerService;

    public LogEventController(KafkaProducerService producerService) {
        this.producerService = producerService;
    }

    @PostMapping("/event")
    public ResponseEntity<String> receiveAndProduceLog(@RequestBody LogEvent logEvent) {
        if(logEvent.getUserId() == null || logEvent.getEventType() == null) {
            return new ResponseEntity<>("Required fields are missing", HttpStatus.BAD_REQUEST);
        }

        producerService.send(logEvent);

        return new ResponseEntity<>("Log event received and sent to Kafka", HttpStatus.ACCEPTED);
    }

}
