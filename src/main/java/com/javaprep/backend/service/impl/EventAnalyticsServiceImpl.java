package com.javaprep.backend.service.impl;

import com.javaprep.backend.dto.AnalyticsEventRequest;
import com.javaprep.backend.entity.AnalyticsEvent;
import com.javaprep.backend.entity.User;
import com.javaprep.backend.repository.AnalyticsEventRepository;
import com.javaprep.backend.repository.UserRepository;
import com.javaprep.backend.service.EventAnalyticsService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.aggregation.AggregationResults;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class EventAnalyticsServiceImpl implements EventAnalyticsService {

    private final AnalyticsEventRepository analyticsEventRepository;
    private final UserRepository userRepository;
    private final MongoTemplate mongoTemplate;

    @Value("${analytics.ignore.emails:shantanu.sd243@gmail.com}")
    private List<String> ignoredEmails;
    
    private java.util.Set<String> ignoredUserIds = new java.util.HashSet<>();
    private java.util.Set<String> unresolvedEmails = null;

    private java.util.Set<String> getIgnoredUserIds() {
        if (unresolvedEmails == null) {
            unresolvedEmails = new java.util.HashSet<>(ignoredEmails);
        }
        
        if (!unresolvedEmails.isEmpty()) {
            java.util.Iterator<String> it = unresolvedEmails.iterator();
            while (it.hasNext()) {
                String email = it.next().trim();
                Optional<User> userOpt = userRepository.findByEmail(email);
                if (userOpt.isPresent()) {
                    ignoredUserIds.add(userOpt.get().getId());
                    it.remove();
                }
            }
        }
        return ignoredUserIds;
    }

    @Override
    public void processEvents(List<AnalyticsEventRequest> eventRequests) {
        if (eventRequests == null || eventRequests.isEmpty()) {
            return;
        }

        java.util.Set<String> ignoreIds = getIgnoredUserIds();

        List<AnalyticsEvent> events = eventRequests.stream()
            .filter(req -> ignoreIds.isEmpty() || req.getUserId() == null || !ignoreIds.contains(req.getUserId()))
            .map(req -> 
                AnalyticsEvent.builder()
                    .eventId(req.getEventId())
                    .eventName(req.getEventName())
                    .userId(req.getUserId())
                    .sessionId(req.getSessionId())
                    .timestamp(req.getTimestamp() != null ? req.getTimestamp() : new Date())
                    .page(req.getPage())
                    .device(req.getDevice())
                    .referrer(req.getReferrer())
                    .properties(req.getProperties())
                    .build()
            ).collect(Collectors.toList());

        if (!events.isEmpty()) {
            analyticsEventRepository.saveAll(events);
            log.debug("Saved {} analytics events", events.size());
        }
    }

    @Override
    public Map<String, Object> getDashboardMetrics() {
        Map<String, Object> metrics = new HashMap<>();
        
        Date now = new Date();
        Date fiveMinsAgo = new Date(now.getTime() - (5 * 60 * 1000L));
        Date oneDayAgo = new Date(now.getTime() - (24 * 60 * 60 * 1000L));
        Date sevenDaysAgo = new Date(now.getTime() - (7 * 24 * 60 * 60 * 1000L));
        Date thirtyDaysAgo = new Date(now.getTime() - (30L * 24 * 60 * 60 * 1000L));

        metrics.put("realtimeUsers", getUniqueUsersCount(fiveMinsAgo, now));
        metrics.put("dau", getUniqueUsersCount(oneDayAgo, now));
        metrics.put("wau", getUniqueUsersCount(sevenDaysAgo, now));
        metrics.put("mau", getUniqueUsersCount(thirtyDaysAgo, now));
        
        metrics.put("dailyPageViews", analyticsEventRepository.countByEventNameAndTimestampBetween("PAGE_VIEW", oneDayAgo, now));

        metrics.put("activityTrends", getActivityTrends(sevenDaysAgo, now));
        metrics.put("deviceDistribution", getDeviceDistribution());
        metrics.put("topPages", getTopPages());
        metrics.put("topSearches", getTopSearches());

        return metrics;
    }

    private List<Map<String, Object>> getActivityTrends(Date start, Date end) {
        List<Map<String, Object>> trends = new java.util.ArrayList<>();
        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("EEE");
        
        for (int i = 6; i >= 0; i--) {
            Date dayStart = new Date(end.getTime() - ((i + 1) * 24 * 60 * 60 * 1000L));
            Date dayEnd = new Date(end.getTime() - (i * 24 * 60 * 60 * 1000L));
            
            String dayName = sdf.format(dayEnd);
            long activeUsers = getUniqueUsersCount(dayStart, dayEnd);
            long pageViews = analyticsEventRepository.countByEventNameAndTimestampBetween("PAGE_VIEW", dayStart, dayEnd);
            
            Map<String, Object> dayData = new HashMap<>();
            dayData.put("name", dayName);
            dayData.put("activeUsers", activeUsers);
            dayData.put("pageViews", pageViews);
            trends.add(dayData);
        }
        return trends;
    }

    private List<Map<String, Object>> getDeviceDistribution() {
        Aggregation agg = Aggregation.newAggregation(
            Aggregation.match(Criteria.where("device.type").ne(null).and("sessionId").ne(null)),
            Aggregation.group("device.type").addToSet("sessionId").as("uniqueUsers"),
            Aggregation.project().and("uniqueUsers").size().as("users").and("_id").as("name")
        );
        AggregationResults<Map> results = mongoTemplate.aggregate(agg, "analytics_events", Map.class);
        return results.getMappedResults().stream()
                .map(m -> (Map<String, Object>) m)
                .collect(Collectors.toList());
    }

    private List<Map<String, Object>> getTopPages() {
        Aggregation agg = Aggregation.newAggregation(
            Aggregation.match(Criteria.where("eventName").is("PAGE_VIEW")),
            Aggregation.group("page").count().as("views"),
            Aggregation.project("views").and("_id").as("page"),
            Aggregation.sort(org.springframework.data.domain.Sort.Direction.DESC, "views"),
            Aggregation.limit(5)
        );
        AggregationResults<Map> results = mongoTemplate.aggregate(agg, "analytics_events", Map.class);
        return results.getMappedResults().stream()
                .map(m -> (Map<String, Object>) m)
                .collect(Collectors.toList());
    }

    private List<Map<String, Object>> getTopSearches() {
        Aggregation agg = Aggregation.newAggregation(
            Aggregation.match(Criteria.where("eventName").is("SEARCH_PERFORMED").and("properties.searchTerm").ne(null)),
            Aggregation.group("properties.searchTerm").count().as("count"),
            Aggregation.project("count").and("_id").as("searchTerm"),
            Aggregation.sort(org.springframework.data.domain.Sort.Direction.DESC, "count"),
            Aggregation.limit(5)
        );
        AggregationResults<Map> results = mongoTemplate.aggregate(agg, "analytics_events", Map.class);
        return results.getMappedResults().stream()
                .map(m -> (Map<String, Object>) m)
                .collect(Collectors.toList());
    }

    private long getUniqueUsersCount(Date start, Date end) {
        Aggregation agg = Aggregation.newAggregation(
            Aggregation.match(Criteria.where("timestamp").gte(start).lte(end).and("sessionId").ne(null)),
            Aggregation.group("sessionId"),
            Aggregation.count().as("count")
        );

        AggregationResults<Map> results = mongoTemplate.aggregate(agg, "analytics_events", Map.class);
        Map<String, Object> mappedResult = results.getUniqueMappedResult();
        if (mappedResult != null && mappedResult.get("count") != null) {
            return ((Number) mappedResult.get("count")).longValue();
        }
        return 0;
    }
}
