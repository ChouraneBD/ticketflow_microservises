package com.ticketflow.notificationservice.service;

import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
public class TelegramLinkCodeService {

    private final Map<String, LinkCode> codes = new HashMap<>();

    private record LinkCode(
            String customerId,
            Instant expiresAt
    ) {
    }

    public synchronized String generateCode(String customerId) {

        if (customerId == null || customerId.isBlank()) {
            throw new IllegalArgumentException("Invalid customer ID");
        }

        Instant now = Instant.now();

        // Supprimer les codes expirés et les anciens codes du client
        codes.values().removeIf(code ->
                !code.expiresAt().isAfter(now)
                || code.customerId().equals(customerId)
        );

        String code = UUID.randomUUID().toString();

        codes.put(
                code,
                new LinkCode(customerId, now.plusSeconds(300))
        );

        return code;
    }

    public synchronized Optional<String> consumeCode(String code) {

        LinkCode linkCode = codes.remove(code);

        if (linkCode == null) {
            return Optional.empty();
        }

        if (!linkCode.expiresAt().isAfter(Instant.now())) {
            return Optional.empty();
        }

        return Optional.of(linkCode.customerId());
    }
}