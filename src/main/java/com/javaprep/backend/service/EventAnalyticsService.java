package com.javaprep.backend.service;

import com.javaprep.backend.dto.AnalyticsEventRequest;

import java.util.List;
import java.util.Map;

public interface EventAnalyticsService {
    void processEvents(List<AnalyticsEventRequest> eventRequests);
    Map<String, Object> getDashboardMetrics();
}
