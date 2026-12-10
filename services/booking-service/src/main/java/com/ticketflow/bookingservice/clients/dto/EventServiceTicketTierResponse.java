package com.ticketflow.bookingservice.clients.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record EventServiceTicketTierResponse(
        Long id,
        String name,
        BigDecimal price,
        int quantity,
        Instant salesStartDate,
        Instant salesEndDate,
        Long eventId) {
}
