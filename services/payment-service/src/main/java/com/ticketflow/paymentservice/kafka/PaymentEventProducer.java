package com.ticketflow.paymentservice.kafka;

import com.ticketflow.paymentservice.entity.PaymentAttempt;
import com.ticketflow.paymentservice.enums.PaymentStatus;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Component
@Profile("standalone & demo & kafka-demo & !prod & !production")
public class PaymentEventProducer {

    private final KafkaTemplate<String, String> kafka;
    private final JsonMapper mapper;

    @Value("${ticketflow.kafka.payment-succeeded}")
    private String successTopic;

    @Value("${ticketflow.kafka.payment-failed}")
    private String failureTopic;

    public PaymentEventProducer(
            KafkaTemplate<String, String> kafka,
            JsonMapper mapper) {

        this.kafka = kafka;
        this.mapper = mapper;
    }

    public void publish(PaymentAttempt payment) {

        if (payment.status == PaymentStatus.PENDING) {
            return;
        }

        boolean success =
            payment.status == PaymentStatus.SUCCEEDED;

        String type = success
            ? "PaymentSucceeded"
            : "PaymentFailed";

        String topic = success
            ? successTopic
            : failureTopic;

        var event = Map.of(
            "eventId", payment.id.toString(),
            "type", type,
            "schemaVersion", 1,
            "occurredAt", Instant.now().toString(),
            "aggregateId", payment.id.toString(),
            "correlationId", UUID.nameUUIDFromBytes(
                payment.bookingReference.getBytes(
                    java.nio.charset.StandardCharsets.UTF_8
                )
            ).toString(),
            "payload", Map.of(
                "paymentId", payment.id.toString(),
                "bookingReference", payment.bookingReference,
                "customerId", payment.customerId,
                "amount", payment.amount,
                "currency", payment.currency,
                "status", payment.status.name()
            )
        );

        try {
            kafka.send(
                topic,
                payment.bookingReference,
                mapper.writeValueAsString(event)
            ).get(10, TimeUnit.SECONDS);

            System.out.println("Kafka event sent: " + type);

        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(exception);
        } catch (Exception exception) {
            throw new IllegalStateException(
                "Kafka publication failed", exception
            );
        }
    }
}
