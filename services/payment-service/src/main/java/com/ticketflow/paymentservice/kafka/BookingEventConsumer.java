package com.ticketflow.paymentservice.kafka;

import com.ticketflow.paymentservice.service.PaymentService;

import org.springframework.context.annotation.Profile;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;

@Component
@Profile("standalone & demo & kafka-demo & !prod & !production")
public class BookingEventConsumer {

    private final PaymentService paymentService;
    private final JsonMapper mapper;

    public BookingEventConsumer(
            PaymentService paymentService,
            JsonMapper mapper) {

        this.paymentService = paymentService;
        this.mapper = mapper;
    }

    public record BookingPayload(
        String bookingReference,
        String customerId,
        BigDecimal amount,
        String currency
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
        topics = "${ticketflow.kafka.booking-created}"
    )
    public void consume(String message) {

        BookingEvent event =
            mapper.readValue(message, BookingEvent.class);

        if (!"BookingCreated".equals(event.type())
                || event.schemaVersion() != 1) {
            throw new IllegalArgumentException(
                "Unsupported event"
            );
        }

        BookingPayload data = event.payload();

        if (data == null
                || data.bookingReference() == null
                || data.bookingReference().isBlank()
                || data.customerId() == null
                || data.customerId().isBlank()
                || data.amount() == null
                || data.amount().signum() <= 0
                || data.currency() == null
                || !data.currency().matches("[A-Z]{3}")) {
            throw new IllegalArgumentException(
                "Invalid booking payload"
            );
        }

        var payment = paymentService.create(
            data.bookingReference(),
            data.customerId(),
            data.amount(),
            data.currency(),
            "booking:" + data.bookingReference()
        );

        System.out.println(
            "BookingCreated received - Payment ID: "
            + payment.id
        );
    }
}
