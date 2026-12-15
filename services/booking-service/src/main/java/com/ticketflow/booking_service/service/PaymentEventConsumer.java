package com.ticketflow.booking_service.service;
import com.fasterxml.jackson.databind.JsonNode;
import com.ticketflow.booking_service.entities.ProcessedMessage;
import com.ticketflow.booking_service.repositorys.ProcessedMessageRepository;
import java.math.BigDecimal;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
@Component
public class PaymentEventConsumer {
 private final ProcessedMessageRepository inbox; private final BookingService bookings;
 @Value("${booking.kafka.payment-succeeded-topic:payment.succeeded}") private String succeededTopic;
 @Value("${booking.kafka.payment-failed-topic:payment.failed}") private String failedTopic;
 public PaymentEventConsumer(ProcessedMessageRepository inbox,BookingService bookings){this.inbox=inbox;this.bookings=bookings;}
 /** [WAITING FOR DEV 4] Payload and topic contract pending; currently accepts the documented sample envelope. */
 @KafkaListener(topics="${booking.kafka.payment-succeeded-topic:payment.succeeded}")
 @Transactional
 public void succeeded(JsonNode event){if(!begin(event))return;JsonNode p=event.path("payload");bookings.paymentSucceeded(p.path("bookingReference").asText(),new BigDecimal(p.path("amount").asText()),p.path("currency").asText());}
 /** [WAITING FOR DEV 4] Payload and topic contract pending; currently accepts the documented sample envelope. */
 @KafkaListener(topics="${booking.kafka.payment-failed-topic:payment.failed}")
 @Transactional
 public void failed(JsonNode event){if(!begin(event))return;bookings.paymentFailed(event.path("payload").path("bookingReference").asText());}
 private boolean begin(JsonNode event){String id=event.path("eventId").asText(null);if(id==null||id.isBlank())throw new IllegalArgumentException("eventId is required");if(inbox.existsById(id))return false;try{inbox.saveAndFlush(new ProcessedMessage(id));return true;}catch(DataIntegrityViolationException duplicate){return false;}}
}
