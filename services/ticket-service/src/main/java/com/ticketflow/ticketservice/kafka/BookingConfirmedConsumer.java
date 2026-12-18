package com.ticketflow.ticketservice.kafka;

import com.ticketflow.ticketservice.service.TicketService;

import org.springframework.context.annotation.Profile;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import tools.jackson.databind.json.JsonMapper;

import java.util.List;

@Component
@Profile("standalone & demo & !prod & !production")
public class BookingConfirmedConsumer {

    private final TicketService service;
    private final JsonMapper mapper;

    public BookingConfirmedConsumer(
            TicketService service,
            JsonMapper mapper) {

        this.service = service;
        this.mapper = mapper;
    }

    public record BookingPayload(
        String bookingReference,
        String customerId,
        String eventId,
        List<TicketService.BookingLine> lines
    ) {}

    public record BookingEvent(
        String eventId,
        String type,
        int schemaVersion,
        String occurredAt,
        String aggregateId,
        String correlationId,
        BookingPayload payload
    ) {}

    @KafkaListener(
        topics = "${ticketflow.kafka.booking-confirmed}"
    )
    public void consume(String message) {

        BookingEvent event =
            mapper.readValue(message, BookingEvent.class);

        if (!"BookingConfirmed".equals(event.type())
                || event.schemaVersion() != 1
                || event.payload() == null) {

            throw new IllegalArgumentException(
                "Invalid booking event");
        }

        BookingPayload data = event.payload();

        var tickets = service.issueTickets(
            data.bookingReference(),
            data.customerId(),
            data.eventId(),
            event.correlationId(),
            data.lines()
        );

        System.out.println(
            "BookingConfirmed processed - Tickets: "
            + tickets.size()
        );
    }
}
