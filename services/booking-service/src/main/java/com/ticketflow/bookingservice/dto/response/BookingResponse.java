package com.ticketflow.bookingservice.dto.response;

import com.ticketflow.bookingservice.entities.Booking;
import com.ticketflow.bookingservice.entities.BookingStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record BookingResponse(
        Long id,
        String bookingReference,
        Long customerId,
        BookingStatus status,
        BigDecimal totalAmount,
        String currency,
        Instant createdAt,
        Instant updatedAt,
        Instant expiresAt,
        Instant confirmedAt,
        Instant cancelledAt,
        List<BookingLineResponse> lines) {

    public static BookingResponse from(Booking booking) {
        return new BookingResponse(booking.getId(), booking.getBookingReference(), booking.getCustomerId(),
                booking.getStatus(), booking.getTotalAmount(), booking.getCurrency(), booking.getCreatedAt(),
                booking.getUpdatedAt(), booking.getExpiresAt(), booking.getConfirmedAt(), booking.getCancelledAt(),
                booking.getLines().stream().map(BookingLineResponse::from).toList());
    }
}
