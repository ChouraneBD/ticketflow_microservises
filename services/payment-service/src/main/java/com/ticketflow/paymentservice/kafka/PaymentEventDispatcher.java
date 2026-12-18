package com.ticketflow.paymentservice.kafka;

import com.ticketflow.paymentservice.enums.PaymentStatus;
import com.ticketflow.paymentservice.repository.PaymentRepository;

import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@EnableScheduling
@Profile("standalone & demo & kafka-demo & !prod & !production")
public class PaymentEventDispatcher {

    private final PaymentRepository repository;
    private final PaymentEventProducer producer;

    public PaymentEventDispatcher(
            PaymentRepository repository,
            PaymentEventProducer producer) {

        this.repository = repository;
        this.producer = producer;
    }

    @Scheduled(fixedDelay = 5000)
    public void dispatch() {

        var payments = repository
            .findTop20ByStatusNotAndResultPublishedFalseOrderByCreatedAtAsc(
                PaymentStatus.PENDING
            );

        for (var payment : payments) {
            try {
                producer.publish(payment);

                payment.resultPublished = true;
                repository.saveAndFlush(payment);

            } catch (Exception exception) {
                System.err.println(
                    "Payment event publication failed; retry later"
                );
            }
        }
    }
}
