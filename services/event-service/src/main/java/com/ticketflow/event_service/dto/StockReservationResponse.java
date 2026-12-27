package com.ticketflow.event_service.dto;

import java.util.List;

public record StockReservationResponse(
        Long eventId,
        String bookingReference,
        String status,
        List<TicketTierDto> updatedTiers) {
}