package com.ticketflow.notificationservice.repository;

import com.ticketflow.notificationservice.entity.TelegramLink;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TelegramLinkRepository
        extends JpaRepository<TelegramLink, String> {

    Optional<TelegramLink> findByChatId(String chatId);

    boolean existsByChatId(String chatId);

}