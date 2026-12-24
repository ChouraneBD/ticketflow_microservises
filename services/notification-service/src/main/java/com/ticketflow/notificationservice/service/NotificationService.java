package com.ticketflow.notificationservice.service;

import com.ticketflow.common.events.TicketIssuedEvent;
import com.ticketflow.notificationservice.entity.ProcessedEvent;
import com.ticketflow.notificationservice.entity.TelegramLink;
import com.ticketflow.notificationservice.repository.ProcessedEventRepository;
import com.ticketflow.notificationservice.repository.TelegramLinkRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class NotificationService {

    private static final Logger log =
            LoggerFactory.getLogger(NotificationService.class);

    private final ProcessedEventRepository repository;
    private final TelegramLinkRepository telegramLinkRepository;
    private final TelegramService telegramService;

    public NotificationService(
            ProcessedEventRepository repository,
            TelegramLinkRepository telegramLinkRepository,
            TelegramService telegramService) {

        this.repository = repository;
        this.telegramLinkRepository = telegramLinkRepository;
        this.telegramService = telegramService;
    }

    @Transactional
    public void notifyTicketIssued(TicketIssuedEvent event) {

        // 1. Vérification des doublons
        if (repository.existsByEventId(event.eventId())) {

            log.warn("Duplicate event ignored: {}",
                    event.eventId());

            return;
        }

        // 2. Validation des données
        TicketIssuedEvent.Payload payload = event.payload();

        if (payload.customerId() == null
                || payload.customerId().isBlank()
                || payload.bookingReference() == null
                || payload.bookingReference().isBlank()) {

            throw new IllegalArgumentException(
                    "Missing notification information"
            );
        }

        // 3. Préparation du message
        String message = buildTicketMessage(payload);

        // 4. Réservation de l'événement dans la transaction
        repository.saveAndFlush(
                new ProcessedEvent(event.eventId())
        );

        log.info("Notification prepared for event: {}",
                event.eventId());

        // 5. Recherche du compte Telegram
        Optional<TelegramLink> link =
                telegramLinkRepository.findById(
                        payload.customerId()
                );

        if (link.isEmpty()) {

            log.info("Telegram account not linked for event: {}",
                    event.eventId());

            return;
        }

        // 6. Envoi Telegram
        String chatId = link.get().getChatId();

        boolean sent = telegramService.sendMessage(
                chatId,
                message
        );

        if (sent) {

            log.info("Telegram notification sent: {}",
                    event.eventId());

        } else {

            log.info("Telegram disabled for event: {}",
                    event.eventId());
        }
    }

    private String buildTicketMessage(
            TicketIssuedEvent.Payload payload) {

        return """
                TicketFlow - Confirmation

                Votre billet est disponible !

                Référence : %s
                Ticket ID : %s

                Merci pour votre confiance.
                """.formatted(
                    payload.bookingReference(),
                    payload.ticketId()
                );
    }
}