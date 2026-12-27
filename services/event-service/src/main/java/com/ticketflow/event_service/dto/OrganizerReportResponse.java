package com.ticketflow.event_service.dto;

import com.ticketflow.event_service.entities.EventStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record OrganizerReportResponse(
        Instant generatedAt,
        String organizerId,
        int totalEvents,
        List<EventSummary> events) {
    public record EventSummary(
            Long eventId,
            String title,
            EventStatus status,
            int totalCapacity,
            int reservedSeats,
            int availableCapacity,
            double fillRatePercent,
            BigDecimal estimatedRevenue,
            String currency) {
    }
}