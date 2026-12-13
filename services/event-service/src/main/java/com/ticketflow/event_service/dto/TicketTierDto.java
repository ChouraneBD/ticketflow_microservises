package com.ticketflow.event_service.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record TicketTierDto(
        Long id,
        @NotBlank String name,
        @NotNull @DecimalMin("0.00") BigDecimal unitPrice,
        @NotBlank String currency,
        @NotNull @Min(1) Integer totalCapacity,
        Integer availableCapacity,
        @NotNull @Min(1) Integer maxPerOrder) {
}