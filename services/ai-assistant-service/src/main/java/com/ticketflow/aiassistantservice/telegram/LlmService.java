package com.ticketflow.aiassistantservice.telegram;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.http.client.SimpleClientHttpRequestFactory;

import tools.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class LlmService {

    private final RestClient restClient;
    private final ConversationService conversationService;
    private final String model;

    public LlmService(
            ConversationService conversationService,
            @Value("${ollama.url:http://localhost:11434}") String url,
            @Value("${ollama.model:qwen2.5:3b}") String model) {

        this.conversationService = conversationService;
        this.model = model;

        SimpleClientHttpRequestFactory factory =
                new SimpleClientHttpRequestFactory();

        factory.setConnectTimeout(5000);
        factory.setReadTimeout(120000);

        this.restClient = RestClient.builder()
                .baseUrl(url)
                .requestFactory(factory)
                .build();
    }

    public String generateResponse(Long chatId, String question) {

        List<Map<String, String>> messages = new ArrayList<>();

        // Instructions de l'assistant
        messages.add(Map.of(
                "role", "system",
                "content", """
                    Tu es l'assistant intelligent de TicketFlow,
                    une plateforme de réservation de billets.

                    Aide les utilisateurs concernant les événements,
                    les réservations, les paiements et les billets.

                    Réponds dans la langue de l'utilisateur.
                    Donne des réponses courtes et claires.

                    N'invente jamais de prix, de disponibilités
                    ou de réservations.

                    Tu ne disposes pas encore d'un accès direct
                    aux données réelles des clients.

                    Ne demande jamais de mot de passe ou de token.
                    """
        ));

        // Historique de la conversation
        for (ConversationService.Message message :
                conversationService.getHistory(chatId)) {

            messages.add(Map.of(
                    "role", message.role(),
                    "content", message.content()
            ));
        }

        // Nouvelle question
        messages.add(Map.of(
                "role", "user",
                "content", question
        ));

        try {

            JsonNode response = restClient.post()
                    .uri("/api/chat")
                    .body(Map.of(
                            "model", model,
                            "messages", messages,
                            "stream", false,
                            "options", Map.of(
                                    "temperature", 0.3,
                                    "num_predict", 300
                            )
                    ))
                    .retrieve()
                    .body(JsonNode.class);

            if (response == null) {
                return "Aucune réponse disponible.";
            }

            String answer = response
                    .path("message")
                    .path("content")
                    .asString("");

            if (answer.isBlank()) {
                return "Je ne peux pas répondre actuellement.";
            }

            if (answer.length() > 4000) {
                answer = answer.substring(0, 4000);
            }

            conversationService.addMessage(
                    chatId, "user", question
            );

            conversationService.addMessage(
                    chatId, "assistant", answer
            );

            return answer;

        } catch (RestClientException e) {

            return "Assistant IA temporairement indisponible.";
        }
    }
}