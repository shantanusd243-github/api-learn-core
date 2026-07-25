package com.javaprep.backend.dto;

import com.javaprep.backend.entity.AnalyticsEvent;
import lombok.Data;

import java.util.Date;
import java.util.Map;

@Data
public class AnalyticsEventRequest {
    private String eventId;
    private String eventName;
    private String userId;
    private String sessionId;
    private Date timestamp;
    private String page;
    private AnalyticsEvent.DeviceInfo device;
    private String referrer;
    private Map<String, Object> properties;
}
