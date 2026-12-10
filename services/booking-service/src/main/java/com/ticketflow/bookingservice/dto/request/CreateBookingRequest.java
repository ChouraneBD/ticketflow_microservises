package com.ticketflow.bookingservice.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;

public record CreateBookingRequest(
        @NotNull @Positive Long eventId,
        @Positive Long customerId,
        @NotEmpty @Size(max = 20) List<@Valid BookingLineRequest> lines,
        @NotBlank @Size(max = 100) String idempotencyKey) {
}
