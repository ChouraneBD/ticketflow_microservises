package com.ticketflow.customerservice.clients;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

@FeignClient(name = "booking-service")
public interface BookingServiceClient {
    @GetMapping("/api/v1/bookings/customer/{id}")
    BookingPage history(@RequestHeader("Authorization") String authorization, @PathVariable("id") Long id,
                     @RequestParam("page") int page, @RequestParam("size") int size);

    @GetMapping("/api/v1/bookings/customer/{id}/statistics")
    BookingStatistics statistics(@RequestHeader("Authorization") String authorization, @PathVariable("id") Long id);

    record BookingPage(List<BookingSummary> content, int page, int size, long totalElements, int totalPages) {}

    record BookingSummary(Long id, String bookingReference, Long customerId, String status, BigDecimal totalAmount,
                          String currency, Instant createdAt, Instant updatedAt, Instant expiresAt, Instant confirmedAt,
                          Instant cancelledAt, List<BookingLine> lines) {}

    record BookingLine(Long id, Long eventId, Long ticketTierId, String eventTitle, String ticketTierName,
                       BigDecimal unitPrice, int quantity, BigDecimal subtotal) {}

    record BookingStatistics(long confirmedBookings, long distinctBookedEvents, Map<String, BigDecimal> totalSpentByCurrency) {}
}
