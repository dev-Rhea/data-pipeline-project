package com.project.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
@AllArgsConstructor
public class LogEvent {

    private String eventId;
    private String userId;
    private String eventType;
    private String pageUrl;
    private String ipAddress;
    private String timestamp;
    private String metadata;

    /**
     * 로그 이벤트 생성 메서드
     * @param userId
     * @param eventType
     * @param pageUrl
     * @param ipAddress
     * @param metadata
     * @return LogEvent
     */
    public static LogEvent create(String userId, String eventType, String pageUrl, String ipAddress, String metadata) {
        return new LogEvent(
            java.util.UUID.randomUUID().toString(),
            userId,
            eventType,
            pageUrl,
            ipAddress,
            java.time.Instant.now().toString(),
            metadata
        );
    }

}
