package com.ticketflow.event_service.kafka;

import java.time.Instant;
import java.util.Map;

public record EventDomainMessage(
        String eventId,
        String type,
        int schemaVersion,
        Instant occurredAt,
        String aggregateId,
        String correlationId,
        Map<String, Object> payload) {
}