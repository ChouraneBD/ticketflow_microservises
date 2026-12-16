package com.ticketflow.booking_service.config;

import com.ticketflow.booking_service.service.BookingEventPublisher;
import com.ticketflow.booking_service.service.PaymentEventConsumer;
import org.mockito.Mockito;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.kafka.core.KafkaTemplate;

@TestConfiguration
public class TestKafkaConfig {

    @Bean
    @Primary
    public KafkaTemplate<String, String> kafkaTemplate() {
        return Mockito.mock(KafkaTemplate.class);
    }

    @Bean
    @Primary
    public BookingEventPublisher bookingEventPublisher() {
        return Mockito.mock(BookingEventPublisher.class);
    }

    @Bean
    @Primary
    public PaymentEventConsumer paymentEventConsumer() {
        return Mockito.mock(PaymentEventConsumer.class);
    }
}
