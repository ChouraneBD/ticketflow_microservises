package com.ticketflow.notificationservice.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.Map;

@Service
public class TelegramService {

    private final RestClient restClient;
    private final String token;
    private final boolean enabled;

    public TelegramService(
            @Value("${telegram.bot.token}") String token,
            @Value("${telegram.bot.enabled}") boolean enabled) {

        this.token = token;
        this.enabled = enabled;

        this.restClient = RestClient.builder()
                .baseUrl("https://api.telegram.org")
                .build();
    }

    public boolean sendMessage(String chatId, String message) {

        if (!enabled || token.isBlank()) {
            return false;
        }

        if (chatId == null || chatId.isBlank()) {
            throw new IllegalArgumentException("Missing chat ID");
        }

        try {
            Map<?, ?> response = restClient.post()
                    .uri("/bot{token}/sendMessage", token)
                    .body(Map.of(
                            "chat_id", chatId,
                            "text", message
                    ))
                    .retrieve()
                    .body(Map.class);

            if (response == null
                    || !Boolean.TRUE.equals(response.get("ok"))) {
                throw new IllegalStateException(
                        "Telegram rejected the message"
                );
            }

            return true;

        } catch (RestClientException e) {
            throw new IllegalStateException(
                    "Telegram delivery failed"
            );
        }
    }
}