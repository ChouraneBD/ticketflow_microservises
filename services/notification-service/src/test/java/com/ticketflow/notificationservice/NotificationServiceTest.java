package com.ticketflow.notificationservice;

import com.ticketflow.notificationservice.kafka.TicketIssuedConsumer;
import com.ticketflow.notificationservice.repository.ProcessedEventRepository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
        "spring.cloud.config.enabled=false",
        "spring.kafka.listener.auto-startup=false",
        "spring.datasource.url=jdbc:h2:mem:notificationtest",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "telegram.bot.enabled=false"
})
class NotificationServiceTest {

    @Autowired
    private TicketIssuedConsumer consumer;

    @Autowired
    private ProcessedEventRepository repository;

    @Test
    void shouldProcessTicketIssuedEvent() {

        UUID eventId = UUID.randomUUID();

        String message = createMessage(eventId);

        consumer.consume(message);

        assertTrue(repository.existsByEventId(eventId));
    }

    @Test
    void shouldIgnoreDuplicateEvent() {

        UUID eventId = UUID.randomUUID();

        String message = createMessage(eventId);

        long before = repository.count();

        consumer.consume(message);
        consumer.consume(message);

        assertEquals(before + 1, repository.count());
    }

    @Test
    void shouldRejectInvalidEvent() {

        String message = """
                {
                    "type": "InvalidEvent",
                    "schemaVersion": 1
                }
                """;

        assertThrows(
                IllegalArgumentException.class,
                () -> consumer.consume(message)
        );
    }

    private String createMessage(UUID eventId) {

        return """
                {
                    "eventId": "%s",
                    "type": "TicketIssued",
                    "schemaVersion": 1,
                    "occurredAt": "2026-12-24T12:00:00Z",
                    "aggregateId": "123",
                    "correlationId": "test-001",
                    "payload": {
                        "ticketId": "%s",
                        "bookingReference": "BOOK-001",
                        "customerId": "1",
                        "ticketTierId": "VIP"
                    }
                }
                """.formatted(eventId, UUID.randomUUID());
    }
}