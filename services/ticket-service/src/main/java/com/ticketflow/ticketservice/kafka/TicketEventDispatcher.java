package com.ticketflow.ticketservice.kafka;

import com.ticketflow.ticketservice.repository.TicketRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.*;
import org.springframework.stereotype.Component;

import tools.jackson.databind.json.JsonMapper;

import java.util.Map;
import java.util.concurrent.TimeUnit;

@Component
@EnableScheduling
@Profile("standalone & demo & !prod & !production")
public class TicketEventDispatcher {

    private final TicketRepository repository;
    private final KafkaTemplate<String, String> kafka;
    private final JsonMapper mapper;

    @Value("${ticketflow.kafka.ticket-issued}")
    private String topic;

    public TicketEventDispatcher(
            TicketRepository repository,
            KafkaTemplate<String, String> kafka,
            JsonMapper mapper) {

        this.repository = repository;
        this.kafka = kafka;
        this.mapper = mapper;
    }

    @Scheduled(fixedDelay = 5000)
    public void publishTickets() {

        var tickets = repository
            .findTop20ByIssuedPublishedFalseOrderByIssuedAtAsc();

        for (var ticket : tickets) {

            var event = Map.of(
                "eventId", ticket.id.toString(),
                "type", "TicketIssued",
                "schemaVersion", 1,
                "occurredAt", ticket.issuedAt.toString(),
                "aggregateId", ticket.id.toString(),
                "correlationId", ticket.correlationId,
                "payload", Map.of(
                    "ticketId", ticket.id.toString(),
                    "bookingReference", ticket.bookingReference,
                    "customerId", ticket.customerId,
                    "ticketTierId", ticket.ticketTierId
                )
            );

            try {

                kafka.send(
                    topic,
                    ticket.bookingReference,
                    mapper.writeValueAsString(event)
                ).get(10, TimeUnit.SECONDS);

                ticket.issuedPublished = true;

                repository.saveAndFlush(ticket);

                System.out.println(
                    "Kafka event sent: TicketIssued"
                );

            } catch (InterruptedException exception) {

                Thread.currentThread().interrupt();
                return;

            } catch (Exception exception) {

                System.err.println(
                    "Ticket publication failed: "
                    + exception.getMessage()
                );
            }
        }
    }
}
