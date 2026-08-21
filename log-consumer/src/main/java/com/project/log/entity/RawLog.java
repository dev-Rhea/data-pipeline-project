package com.project.log.entity;

import com.project.model.LogEvent;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Landing Zone. Kafka에서 받은 원본 로그를 가공 없이 적재한다.
 * 키 컬럼 길이는 DW 테이블(dim_user, fact_user_activity)과 맞춘다.
 */
@Entity
@Table(
    name = "raw_log",
    indexes = @Index(name = "idx_raw_log_event_timestamp", columnList = "event_timestamp")
)
@Getter
@NoArgsConstructor
public class RawLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String eventId;

    @Column(nullable = false, length = 50)
    private String userId;

    @Column(nullable = false, length = 50)
    private String eventType;

    @Column(length = 2048)
    private String pageUrl;

    @Column(length = 40)
    private String ipAddress;

    @Column(nullable = false)
    private Instant eventTimestamp;

    @Column(nullable = false)
    private Instant ingestionTimestamp;

    // @Lob 을 쓰면 PostgreSQL 에서 oid(Large Object) 로 매핑되어
    // 일반 SQL 로 읽을 수 없고 참조 없는 객체가 남는다. TEXT 로 저장한다.
    @Column(columnDefinition = "TEXT")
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
            this.eventTimestamp = Instant.now();
        }

        this.ingestionTimestamp = Instant.now();
        this.metadata = event.getMetadata();
    }
}
