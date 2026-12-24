package com.ticketflow.notificationservice.controller;

import com.ticketflow.notificationservice.entity.TelegramLink;
import com.ticketflow.notificationservice.repository.TelegramLinkRepository;
import com.ticketflow.notificationservice.service.TelegramLinkCodeService;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.HttpClientErrorException;

import java.util.Map;
import java.util.Optional;

@RestController
public class TelegramLinkController {

    private final TelegramLinkCodeService codeService;
    private final TelegramLinkRepository repository;
    private final RestClient restClient;
    private final String internalSecret;

    public TelegramLinkController(
            TelegramLinkCodeService codeService,
            TelegramLinkRepository repository,
            @Value("${telegram.internal-secret:}") String internalSecret,
            @Value("${customer.service.url:http://localhost:8087}")
            String customerUrl) {

        this.codeService = codeService;
        this.repository = repository;
        this.internalSecret = internalSecret;

        this.restClient = RestClient.builder()
                .baseUrl(customerUrl)
                .build();
    }

    public record CustomerProfile(
            String keycloakSub,
            String status,
            boolean telegramEnabled
    ) {
    }

    public record LinkRequest(
            String code,
            String chatId
    ) {
    }

    @PostMapping("/api/telegram/link-code")
    public ResponseEntity<?> generateCode(
            @RequestHeader("Authorization") String authorization) {

        if (!authorization.startsWith("Bearer ")) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        try {

            CustomerProfile profile = restClient.get()
                    .uri("/api/v1/me")
                    .header("Authorization", authorization)
                    .retrieve()
                    .body(CustomerProfile.class);

            if (profile == null
                    || profile.keycloakSub() == null
                    || profile.keycloakSub().isBlank()
                    || !"ACTIVE".equals(profile.status())
                    || !profile.telegramEnabled()) {

                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body("Compte inactif ou Telegram désactivé");
            }

            String code = codeService.generateCode(
                    profile.keycloakSub()
            );

            return ResponseEntity.ok(
                    Map.of(
                            "code", code,
                            "expiresIn", 300
                    )
            );

        } catch (HttpClientErrorException e) {

            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("Authentification refusée");

        } catch (RestClientException e) {

            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body("Customer service indisponible");
        }
    }

    @PostMapping("/internal/telegram/link")
    public synchronized ResponseEntity<?> linkAccount(

            @RequestHeader(
                    value = "X-Internal-Secret",
                    defaultValue = ""
            ) String secret,

            @RequestBody LinkRequest request) {

        if (internalSecret.isBlank()
                || !internalSecret.equals(secret)) {

            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .build();
        }

        if (request.code() == null
                || request.code().isBlank()
                || request.chatId() == null
                || !request.chatId().matches("[1-9][0-9]{0,18}")) {

            return ResponseEntity.badRequest()
                    .body("Informations invalides");
        }

        Optional<String> customerId =
                codeService.consumeCode(request.code());

        if (customerId.isEmpty()) {

            return ResponseEntity.badRequest()
                    .body("Code invalide ou expiré");
        }

        if (repository.existsByChatId(request.chatId())
                || repository.existsById(customerId.get())) {

            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body("Compte déjà associé");
        }

        TelegramLink link = new TelegramLink(
                customerId.get(),
                request.chatId()
        );

        repository.saveAndFlush(link);

        return ResponseEntity.ok(
                Map.of("message", "Compte Telegram associé avec succès")
        );
    }
}