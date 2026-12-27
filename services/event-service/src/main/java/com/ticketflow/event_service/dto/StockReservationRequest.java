package com.ticketflow.event_service.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record StockReservationRequest(
        String bookingReference,

        @NotEmpty(message = "items must not be empty") @Valid List<StockItemRequest> items) {
}