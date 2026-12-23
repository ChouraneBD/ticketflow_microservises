package com.ticketflow.common.events;

import java.util.UUID;

public record TicketIssuedEvent(
        UUID eventId,
        String type,
        int schemaVersion,
        String occurredAt,
        String aggregateId,
        String correlationId,
        Payload payload
) {

    public record Payload(
            UUID ticketId,
            String bookingReference,
            String customerId,
            String ticketTierId
    ) {
    }
}