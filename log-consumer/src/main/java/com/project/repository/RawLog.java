package com.project.repository;

import com.project.model.LogEvent;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "raw_logs")
@Getter
@NoArgsConstructor
public class RawLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String eventId;

    @Column(nullable = false)
    private String userId;

    @Column(nullable = false)
    private String eventType;

    @Column(length = 2048)
    private String pageUrl;

    private String ipAddress;

    @Column(nullable = false)
    private Instant eventTimestamp;

    @Column(nullable = false)
    private Instant ingestionTimestamp;

    @Lob
    private String metadata;

    public RawLog(LogEvent event) {
        this.eventId = event.getEventId();
        this.userId = event.getUserId();
        this.eventType = event.getEventType();
        this.pageUrl = event.getPageUrl();
        this.ipAddress = event.getIpAddress();
        // 문자열 timestamp를 Instant 객체로 변환하여 저장
        this.eventTimestamp = Instant.parse(event.getTimestamp());
        // 현재 시각을 적재 시각으로 기록
        this.ingestionTimestamp = Instant.now();
        this.metadata = event.getMetadata();
    }
}
