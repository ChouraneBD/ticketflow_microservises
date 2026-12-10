package com.ticketflow.bookingservice.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record BookingLineRequest(
        @NotNull @Positive Long ticketTierId,
        @Positive int quantity) {
}
