package com.ticketflow.bookingservice.service;

import com.ticketflow.bookingservice.clients.EventServiceClient;
import com.ticketflow.bookingservice.clients.dto.EventServiceEventResponse;
import com.ticketflow.bookingservice.clients.dto.EventServiceTicketTierResponse;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import org.springframework.stereotype.Service;

@Service
@CircuitBreaker(name = "event-service")
@Retry(name = "event-service")
public class EventCatalogService {

    private final EventServiceClient client;

    public EventCatalogService(EventServiceClient client) {
        this.client = client;
    }

    public EventServiceEventResponse getEvent(Long eventId) {
        return client.getEvent(eventId);
    }

    public EventServiceTicketTierResponse getTicketTier(Long eventId, Long tierId) {
        return client.getTicketTier(eventId, tierId);
    }
}
