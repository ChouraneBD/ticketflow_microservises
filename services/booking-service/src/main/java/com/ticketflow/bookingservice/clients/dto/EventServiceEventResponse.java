package com.ticketflow.bookingservice.clients.dto;

import java.time.Instant;
import java.util.List;

public record EventServiceEventResponse(
        Long id,
        String title,
        Instant startsAt,
        Instant startDateTime,
        Instant endDateTime,
        String status,
        int capacity,
        List<Object> ticketTiers) {

    public Instant eventStart() {
        return startDateTime != null ? startDateTime : startsAt;
    }
}
