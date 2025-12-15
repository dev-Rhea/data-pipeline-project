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
@Table(name = "raw_log")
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

        if (event.getTimestamp() != null) {
            this.eventTimestamp = Instant.parse(event.getTimestamp());
        } else {
            System.err.println(
                "WARN: LogEvent timestamp is null for eventId: " + event.getEventId());
            this.eventTimestamp = Instant.now();
        }

        this.ingestionTimestamp = Instant.now();
        this.metadata = event.getMetadata();
    }
}
