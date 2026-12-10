package com.ticketflow.eventservice.dto.response;

import com.ticketflow.eventservice.entities.TicketTier;
import java.math.BigDecimal;
import java.time.Instant;

public record TicketTierResponse(Long id, Long eventId, String name, String description,
                                 BigDecimal price, int quantity, Instant salesStartDate,
                                 Instant salesEndDate) {
    public static TicketTierResponse from(TicketTier tier) {
        return new TicketTierResponse(tier.getId(), tier.getEvent().getId(), tier.getName(),
                tier.getDescription(), tier.getPrice(), tier.getQuantity(),
                tier.getSalesStartDate(), tier.getSalesEndDate());
    }
}
