package com.ticketflow.bookingservice.dto.response;

import com.ticketflow.bookingservice.entities.BookingLine;
import java.math.BigDecimal;

public record BookingLineResponse(
        Long id,
        Long eventId,
        Long ticketTierId,
        String eventTitle,
        String ticketTierName,
        BigDecimal unitPrice,
        int quantity,
        BigDecimal subtotal) {

    public static BookingLineResponse from(BookingLine line) {
        return new BookingLineResponse(line.getId(), line.getEventId(), line.getTicketTierId(),
                line.getEventTitle(), line.getTicketTierName(), line.getUnitPrice(),
                line.getQuantity(), line.getSubtotal());
    }
}
