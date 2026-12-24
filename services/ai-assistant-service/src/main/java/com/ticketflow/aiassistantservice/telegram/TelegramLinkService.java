package com.ticketflow.aiassistantservice.telegram;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.HttpClientErrorException;

import java.util.Map;

@Service
public class TelegramLinkService {

    private final RestClient restClient;
    private final String internalSecret;

    public TelegramLinkService(
            @Value("${notification.service.url:http://localhost:8086}")
            String notificationUrl,
            @Value("${telegram.internal-secret:}")
            String internalSecret) {

        this.internalSecret = internalSecret;

        this.restClient = RestClient.builder()
                .baseUrl(notificationUrl)
                .build();
    }

    public String linkAccount(Long chatId, String code) {

        if (code == null || code.isBlank()) {
            return "Utilisation : /link CODE";
        }

        if (internalSecret.isBlank()) {
            return "Service de liaison non configuré.";
        }

        try {

            restClient.post()
                    .uri("/internal/telegram/link")
                    .header("X-Internal-Secret", internalSecret)
                    .body(Map.of(
                            "chatId", chatId.toString(),
                            "code", code.trim()
                    ))
                    .retrieve()
                    .toBodilessEntity();

            return "Votre compte TicketFlow est associé avec succès !";

        } catch (HttpClientErrorException e) {

            return switch (e.getStatusCode().value()) {
                case 400 -> "Code invalide ou expiré.";
                case 409 -> "Compte déjà associé.";
                default -> "Impossible de lier votre compte.";
            };

        } catch (RestClientException e) {

            return "Service temporairement indisponible.";
        }
    }
}