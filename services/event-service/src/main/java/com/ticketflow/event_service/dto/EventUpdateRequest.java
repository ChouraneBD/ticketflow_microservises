package com.ticketflow.event_service.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record EventUpdateRequest(
        @NotBlank String title,
        String summary,
        String description,
        @NotNull Instant startDate,
        @NotNull Instant endDate,
        String modalities,
        @NotNull Long venueId,
        @NotNull Long categoryId,
        @Valid List<TierUpdate> ticketTiers) {
    public record TierUpdate(
            Long id,
            @NotBlank String name,
            @NotNull BigDecimal unitPrice,
            String currency,
            @Min(1) int totalCapacity,
            @Min(1) int maxPerOrder) {
    }
}