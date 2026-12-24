package com.ticketflow.aiassistantservice.telegram;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ConversationService {

    private static final int MAX_MESSAGES = 10;
    private static final int MAX_CONVERSATIONS = 500;

    private final Map<Long, List<Message>> conversations =
            new LinkedHashMap<>(16, 0.75f, true);

    public record Message(String role, String content) {
    }

    public synchronized void addMessage(
            Long chatId,
            String role,
            String content) {

        List<Message> history = conversations.computeIfAbsent(
                chatId,
                id -> new ArrayList<>()
        );

        history.add(new Message(role, content));

        if (history.size() > MAX_MESSAGES) {
            history.remove(0);
        }

        if (conversations.size() > MAX_CONVERSATIONS) {
            Long oldest = conversations.keySet().iterator().next();
            conversations.remove(oldest);
        }
    }

    public synchronized List<Message> getHistory(Long chatId) {

        return List.copyOf(
                conversations.getOrDefault(chatId, List.of())
        );
    }

    public synchronized void resetConversation(Long chatId) {

        conversations.remove(chatId);
    }
}