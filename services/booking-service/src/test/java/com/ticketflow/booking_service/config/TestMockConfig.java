package com.ticketflow.booking_service.config;

import com.ticketflow.booking_service.service.PaymentEventConsumer;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.kafka.annotation.KafkaListenerAnnotationBeanPostProcessor;
import org.springframework.kafka.core.KafkaTemplate;

import static org.mockito.Mockito.mock;

@TestConfiguration
public class TestMockConfig {

    @Bean
    @Primary
    public KafkaTemplate<String, String> kafkaTemplate() {
        return mock(KafkaTemplate.class);
    }

    @Bean
    @Primary
    public PaymentEventConsumer paymentEventConsumer() {
        return mock(PaymentEventConsumer.class);
    }

    @Bean
    @Primary
    public KafkaListenerAnnotationBeanPostProcessor kafkaListenerAnnotationBeanPostProcessor() {
        return mock(KafkaListenerAnnotationBeanPostProcessor.class);
    }
}
