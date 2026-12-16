package com.ticketflow.booking_service.dto;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;
public record BookingCreateRequest(@NotEmpty List<@Valid BookingLineRequest> lines) {
 public record BookingLineRequest(@NotNull Long eventId, @NotNull Long ticketTierId, @NotNull @Min(1) @Max(20) Integer quantity) {}
}
