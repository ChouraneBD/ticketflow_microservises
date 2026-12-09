package com.ticketflow.customerservice.dto;

import com.ticketflow.customerservice.entities.Customer;
import com.ticketflow.customerservice.entities.CustomerStatus;
import java.time.Instant;

public record ProfileResponse(
        Long id,
        String keycloakSub,
        String firstName,
        String lastName,
        String email,
        String phone,
        boolean emailEnabled,
        boolean telegramEnabled,
        boolean marketingOptOut,
        CustomerStatus status,
        Instant closedAt,
        Instant createdAt) {

    public static ProfileResponse from(Customer c) {
        return new ProfileResponse(
                c.getId(),
                c.getKeycloakSub(),
                c.getFirstName(),
                c.getLastName(),
                c.getEmail(),
                c.getPhone(),
                c.isEmailEnabled(),
                c.isTelegramEnabled(),
                c.isMarketingOptOut(),
                c.getStatus(),
                c.getClosedAt(),
                c.getCreatedAt());
    }
}