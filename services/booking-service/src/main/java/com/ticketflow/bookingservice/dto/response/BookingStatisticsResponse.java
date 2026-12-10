package com.ticketflow.bookingservice.dto.response;

import java.math.BigDecimal;
import java.util.Map;

public record BookingStatisticsResponse(
        long confirmedBookings,
        long distinctBookedEvents,
        Map<String, BigDecimal> totalSpentByCurrency) {
}
