package com.ticketflow.notificationservice.kafka;

import com.ticketflow.common.constants.KafkaTopics;
import com.ticketflow.common.events.TicketIssuedEvent;
import com.ticketflow.notificationservice.service.NotificationService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import tools.jackson.databind.json.JsonMapper;

@Component
public class TicketIssuedConsumer {

    private static final Logger log =
            LoggerFactory.getLogger(TicketIssuedConsumer.class);

    private final JsonMapper jsonMapper;
    private final NotificationService notificationService;

    public TicketIssuedConsumer(
            JsonMapper jsonMapper,
            NotificationService notificationService) {

        this.jsonMapper = jsonMapper;
        this.notificationService = notificationService;
    }

    @KafkaListener(topics = KafkaTopics.TICKET_ISSUED)
    public void consume(String message) {

        TicketIssuedEvent event = jsonMapper.readValue(
                message,
                TicketIssuedEvent.class
        );

        if (event == null
                || !"TicketIssued".equals(event.type())
                || event.schemaVersion() != 1
                || event.eventId() == null
                || event.payload() == null
                || event.payload().ticketId() == null) {

            throw new IllegalArgumentException(
                    "Invalid TicketIssued event"
            );
        }

        log.info("TicketIssued event received: {}",
                event.eventId());

        notificationService.notifyTicketIssued(event);
    }
}