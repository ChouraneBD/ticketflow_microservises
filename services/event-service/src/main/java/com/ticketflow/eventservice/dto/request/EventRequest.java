package com.ticketflow.eventservice.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public record EventRequest(
        @NotBlank @Size(max = 150) String title,
        @NotBlank @Size(max = 2000) String description,
        @NotNull Instant startDateTime,
        @NotNull Instant endDateTime,
        @Size(max = 2048) String imageUrl,
        @NotNull @Positive Long venueId,
        @NotNull @Positive Long categoryId,
        @Positive int capacity) {
}
