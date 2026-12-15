package com.ticketflow.booking_service.service;
import com.ticketflow.booking_service.entities.OutboxMessage;
import com.ticketflow.booking_service.repositorys.OutboxRepository;
import java.util.concurrent.TimeUnit;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
@Component
public class BookingEventPublisher {
 private final OutboxRepository repository; private final KafkaTemplate<String,String> kafka;
 @Value("${booking.kafka.booking-topic:booking.events}") private String topic;
 public BookingEventPublisher(OutboxRepository repository,KafkaTemplate<String,String> kafka){this.repository=repository;this.kafka=kafka;}
 @Scheduled(fixedDelayString="${booking.outbox.delay-ms:1000}")
 @Transactional
 public void publish(){for(OutboxMessage m:repository.findByPublishedAtIsNullOrderByCreatedAtAsc(PageRequest.of(0,50))){
  try{kafka.send(topic,m.getAggregateId(),m.getPayload()).get(5,TimeUnit.SECONDS);m.markPublished();}
  catch(Exception failure){m.failed();}
 }}
}
