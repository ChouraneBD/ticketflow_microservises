package com.ticketflow.booking_service.dto;

import lombok.*;
import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EventResponse {
    private Long id;
    private List<TicketTier> ticketTiers;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class TicketTier {
        private Long id;
        private BigDecimal unitPrice;
        private String currency;
    }
}
