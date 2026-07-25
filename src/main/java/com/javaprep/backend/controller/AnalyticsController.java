package com.javaprep.backend.controller;

import com.javaprep.backend.dto.AnalyticsEventRequest;
import com.javaprep.backend.service.EventAnalyticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/analytics")
@RequiredArgsConstructor
public class AnalyticsController {

    private final EventAnalyticsService eventAnalyticsService;

    @PostMapping("/events")
    public ResponseEntity<Void> recordEvents(@RequestBody List<AnalyticsEventRequest> events) {
        eventAnalyticsService.processEvents(events);
        return ResponseEntity.accepted().build();
    }
}
