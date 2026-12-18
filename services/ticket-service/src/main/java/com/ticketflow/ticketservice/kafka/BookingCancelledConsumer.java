package com.ticketflow.ticketservice.kafka;

import com.ticketflow.ticketservice.service.TicketCancellationService;

import org.springframework.context.annotation.Profile;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import tools.jackson.databind.json.JsonMapper;

@Component
@Profile("standalone & demo & !prod & !production")
public class BookingCancelledConsumer {

    private final TicketCancellationService service;
    private final JsonMapper mapper;

    public BookingCancelledConsumer(
            TicketCancellationService service,
            JsonMapper mapper) {

        this.service = service;
        this.mapper = mapper;
    }

    public record CancellationPayload(
        String bookingReference
    ) {}

    public record CancellationEvent(
        String eventId,
        String type,
        int schemaVersion,
        String occurredAt,
        String aggregateId,
        String correlationId,
        CancellationPayload payload
    ) {}

    @KafkaListener(
        topics = "${ticketflow.kafka.booking-cancelled:dev4.booking.cancelled.v1}"
    )
    public void consume(String message) {

        var event = mapper.readValue(
            message, CancellationEvent.class
        );

        if (!"BookingCancelled".equals(event.type())
                || event.schemaVersion() != 1
                || event.payload() == null) {

            throw new IllegalArgumentException(
                "Invalid cancellation event"
            );
        }

        int count = service.cancelTickets(
            event.payload().bookingReference()
        );

        System.out.println(
            "BookingCancelled processed - Tickets cancelled: "
            + count
        );
    }
}
