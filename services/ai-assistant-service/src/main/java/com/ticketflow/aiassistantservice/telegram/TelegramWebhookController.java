package com.ticketflow.aiassistantservice.telegram;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/telegram")
public class TelegramWebhookController {

    private final TelegramLinkService telegramLinkService;
    private final ConversationService conversationService;
    private final LlmService llmService;
    private final String webhookSecret;

    public TelegramWebhookController(
            @Value("${telegram.webhook.secret:}") String webhookSecret,
            ConversationService conversationService,
            TelegramLinkService telegramLinkService,
            LlmService llmService) {

        this.webhookSecret = webhookSecret;
        this.conversationService = conversationService;
        this.telegramLinkService = telegramLinkService;
        this.llmService = llmService;
    }

@PostMapping(
    value = "/webhook",
    produces = "application/json;charset=UTF-8"
)    public ResponseEntity<?> receiveUpdate(

            @RequestHeader(
                    value = "X-Telegram-Bot-Api-Secret-Token",
                    defaultValue = ""
            ) String secret,

            @RequestBody TelegramUpdate update) {

        // Sécurité du webhook
        if (webhookSecret.isBlank()
                || !webhookSecret.equals(secret)) {

            return ResponseEntity
                    .status(HttpStatus.FORBIDDEN)
                    .build();
        }

        // Validation du message
        if (update.message() == null
                || update.message().chat() == null
                || update.message().chat().id() == null
                || update.message().text() == null) {

            return ResponseEntity.ok().build();
        }

        // Conversations privées uniquement
        if (!"private".equals(update.message().chat().type())) {

            return ResponseEntity.ok().build();
        }

        Long chatId = update.message().chat().id();
        String text = update.message().text().trim();

        String response;

        switch (text) {

            case "/start" -> response = """
                    Bienvenue sur TicketFlow !

                    Je suis votre assistant intelligent.

                    Posez-moi une question concernant
                    les événements et les réservations.

                    Tapez /help pour voir les commandes.
                    """;

            case "/help" -> response = """
                    Commandes disponibles :

                    /start - Démarrer
                    /help - Afficher les commandes
                    /reset - Effacer la conversation
                    /link CODE - Associer votre compte

                    Vous pouvez également poser
                    vos questions directement.
                    """;

            case "/reset" -> {

                conversationService.resetConversation(chatId);

                response = "Conversation réinitialisée avec succès.";
            }

            case "/link" -> {

                response = "Utilisation : /link CODE";
            }

            default -> {

                if (text.startsWith("/link ")) {

                    String code = text.substring(6).trim();

                    response = telegramLinkService.linkAccount(
                            chatId, code
                    );

                } else if (text.startsWith("/") || text.isBlank()) {

                    response = "Commande inconnue. Tapez /help.";

                } else {

                    // Appel du modèle IA Ollama
                    response = llmService.generateResponse(
                            chatId, text
                    );
                }
            }
        }

        return ResponseEntity.ok(
                Map.of(
                        "method", "sendMessage",
                        "chat_id", chatId,
                        "text", response
                )
        );
    }
}