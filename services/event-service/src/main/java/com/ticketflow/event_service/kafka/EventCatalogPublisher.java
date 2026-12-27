package com.ticketflow.event_service.kafka;

import com.ticketflow.event_service.entities.Event;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Component
public class EventCatalogPublisher {

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final boolean kafkaEnabled;
    private final String eventPublishedTopic;
    private final String eventClosedTopic;

    public EventCatalogPublisher(
            @Autowired(required = false) KafkaTemplate<String, Object> kafkaTemplate,
            @Value("${ticketflow.kafka.enabled:false}") boolean kafkaEnabled,
            @Value("${ticketflow.kafka.topics.event-published:ticketflow.event.published}") String eventPublishedTopic,
            @Value("${ticketflow.kafka.topics.event-closed:ticketflow.event.closed}") String eventClosedTopic) {
        this.kafkaTemplate = kafkaTemplate;
        this.kafkaEnabled = kafkaEnabled;
        this.eventPublishedTopic = eventPublishedTopic;
        this.eventClosedTopic = eventClosedTopic;
    }

    public void publishEventPublished(Event event, String correlationId) {
        send("EventPublished", eventPublishedTopic, event, correlationId);
    }

    public void publishEventClosed(Event event, String correlationId) {
        send("EventClosed", eventClosedTopic, event, correlationId);
    }

    private void send(String type, String topic, Event event, String correlationId) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("eventId", event.getId());
        payload.put("title", event.getTitle());
        payload.put("organizerId", event.getOrganizerId());
        payload.put("status", event.getStatus().name());
        payload.put("startDate", event.getStartDate() != null ? event.getStartDate().toString() : null);
        payload.put("endDate", event.getEndDate() != null ? event.getEndDate().toString() : null);

        EventDomainMessage message = new EventDomainMessage(
                UUID.randomUUID().toString(),
                type,
                1,
                Instant.now(),
                String.valueOf(event.getId()),
                (correlationId != null && !correlationId.isBlank()) ? correlationId : UUID.randomUUID().toString(),
                payload);

        if (!kafkaEnabled || kafkaTemplate == null) {
            log.info("[Kafka disabled / standalone] Would publish {} to topic {}: {}", type, topic, message);
            return;
        }

        kafkaTemplate.send(topic, message.aggregateId(), message);
        log.info("Published {} to topic {} (eventId={}, correlationId={})",
                type, topic, message.eventId(), message.correlationId());
    }
}