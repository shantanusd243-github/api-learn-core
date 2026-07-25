package com.javaprep.backend.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.Date;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "analytics_events")
public class AnalyticsEvent {

    @Id
    private String id;

    @Indexed
    private String eventId;

    @Indexed
    private String eventName;

    @Indexed
    private String userId; // null for guests

    @Indexed
    private String sessionId;

    @Indexed
    private Date timestamp;

    private String page;

    private DeviceInfo device;

    private String referrer;

    private Map<String, Object> properties;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DeviceInfo {
        private String type;
        private String browser;
        private String os;
    }
}
