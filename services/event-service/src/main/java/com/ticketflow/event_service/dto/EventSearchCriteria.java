package com.ticketflow.event_service.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record EventSearchCriteria(
        String keyword,
        Instant startDate,
        Instant endDate,
        String city,
        String venue,
        String category,
        BigDecimal minPrice,
        BigDecimal maxPrice) {
}