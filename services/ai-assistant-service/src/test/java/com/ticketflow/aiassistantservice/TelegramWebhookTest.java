package com.ticketflow.aiassistantservice;

import com.ticketflow.aiassistantservice.telegram.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class TelegramWebhookTest {

    private TelegramWebhookController controller;
    private ConversationService conversationService;
    private TelegramLinkService linkService;
    private LlmService llmService;

    private static final String SECRET = "test-secret";

    @BeforeEach
    void setup() {

        conversationService = new ConversationService();

        linkService = mock(TelegramLinkService.class);
        llmService = mock(LlmService.class);

        controller = new TelegramWebhookController(
                SECRET,
                conversationService,
                linkService,
                llmService
        );
    }

    private TelegramUpdate createUpdate(String text) {

        return new TelegramUpdate(
                1L,
                new TelegramUpdate.Message(
                        1L,
                        new TelegramUpdate.Chat(123L, "private"),
                        null,
                        text
                )
        );
    }

    private String send(String text) {

        ResponseEntity<?> response =
                controller.receiveUpdate(
                        SECRET,
                        createUpdate(text)
                );

        Map<?, ?> body = (Map<?, ?>) response.getBody();

        return (String) body.get("text");
    }

    @Test
    void shouldRespondToStart() {

        assertTrue(send("/start").contains("Bienvenue"));
    }

    @Test
    void shouldRespondToHelp() {

        assertTrue(send("/help").contains("/link"));
    }

    @Test
    void shouldResetConversation() {

        conversationService.addMessage(
                123L, "user", "Bonjour"
        );

        send("/reset");

        assertTrue(
                conversationService.getHistory(123L).isEmpty()
        );
    }

    @Test
    void shouldRequestLinkCode() {

        assertTrue(send("/link").contains("CODE"));
    }

    @Test
    void shouldLinkAccount() {

        when(linkService.linkAccount(123L, "ABC123"))
                .thenReturn("Compte associé");

        assertEquals(
                "Compte associé",
                send("/link ABC123")
        );

        verify(linkService).linkAccount(123L, "ABC123");
    }

    @Test
    void shouldCallLlm() {

        when(llmService.generateResponse(123L, "Bonjour"))
                .thenReturn("Bonjour Yassine");

        assertEquals(
                "Bonjour Yassine",
                send("Bonjour")
        );
    }

    @Test
    void shouldRejectInvalidSecret() {

        ResponseEntity<?> response =
                controller.receiveUpdate(
                        "wrong-secret",
                        createUpdate("/start")
                );

        assertEquals(403, response.getStatusCode().value());
    }

    @Test
    void shouldIsolateConversations() {

        conversationService.addMessage(
                123L, "user", "Message privé"
        );

        assertTrue(
                conversationService.getHistory(456L).isEmpty()
        );
    }
}