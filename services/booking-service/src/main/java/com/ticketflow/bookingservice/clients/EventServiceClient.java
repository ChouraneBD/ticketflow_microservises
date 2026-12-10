package com.ticketflow.bookingservice.clients;

import com.ticketflow.bookingservice.clients.dto.EventServiceEventResponse;
import com.ticketflow.bookingservice.clients.dto.EventServiceTicketTierResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "event-service")
public interface EventServiceClient {

    @GetMapping("/api/events/{eventId}")
    void validateLegacyEvent(@PathVariable("eventId") Long eventId);

    @GetMapping("/api/v1/events/{eventId}")
    EventServiceEventResponse getEvent(@PathVariable("eventId") Long eventId);

    @GetMapping("/api/v1/events/{eventId}/ticket-tiers/{tierId}")
    EventServiceTicketTierResponse getTicketTier(
            @PathVariable("eventId") Long eventId,
            @PathVariable("tierId") Long tierId);
}
