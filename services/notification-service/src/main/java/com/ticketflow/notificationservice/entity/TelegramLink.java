package com.ticketflow.notificationservice.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "telegram_links")
public class TelegramLink {

    @Id
    private String customerId;

    @Column(nullable = false, unique = true)
    private String chatId;

    @Column(nullable = false)
    private Instant linkedAt;

    protected TelegramLink() {
    }

    public TelegramLink(String customerId, String chatId) {
        this.customerId = customerId;
        this.chatId = chatId;
        this.linkedAt = Instant.now();
    }

    public String getCustomerId() {
        return customerId;
    }

    public String getChatId() {
        return chatId;
    }

    public Instant getLinkedAt() {
        return linkedAt;
    }
}