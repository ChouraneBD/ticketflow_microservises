package com.ticketflow.booking_service.dto;
import com.ticketflow.booking_service.entities.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
public record BookingResponse(String reference, String customerId, BookingStatus status, BigDecimal totalAmount,
 String currency, Instant expiresAt, Instant createdAt, List<Line> lines) {
 public record Line(Long eventId, Long ticketTierId, Integer quantity, BigDecimal unitPrice, BigDecimal lineTotal) {}
 public static BookingResponse from(Booking b){return new BookingResponse(b.getReference(),b.getCustomerId(),b.getStatus(),b.getTotalAmount(),b.getCurrency(),b.getExpiresAt(),b.getCreatedAt(),b.getLines().stream().map(l->new Line(l.getEventId(),l.getTicketTierId(),l.getQuantity(),l.getUnitPrice(),l.getLineTotal())).toList());}
}
