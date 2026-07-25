package com.javaprep.backend.repository;

import com.javaprep.backend.entity.AnalyticsEvent;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.Date;
import java.util.List;

@Repository
public interface AnalyticsEventRepository extends MongoRepository<AnalyticsEvent, String> {
    List<AnalyticsEvent> findByTimestampBetween(Date start, Date end);
    long countByEventNameAndTimestampBetween(String eventName, Date start, Date end);
}
