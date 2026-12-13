package com.ticketflow.event_service.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;

public record EventRequest(
        @NotBlank(message = "Title is required") String title,
        String summary,
        String description,
        String organizerId,
        @NotNull(message = "Start date is required") Instant startDate,
        @NotNull(message = "End date is required") Instant endDate,
        String modalities,
        @NotNull(message = "Venue ID is required") Long venueId,
        @NotNull(message = "Category ID is required") Long categoryId,
        @NotEmpty(message = "At least one ticket tier is required") @Valid List<TicketTierDto> ticketTiers) {
}