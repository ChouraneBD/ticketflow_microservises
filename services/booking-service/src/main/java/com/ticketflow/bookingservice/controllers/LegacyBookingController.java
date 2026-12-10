package com.ticketflow.bookingservice.controllers;

import com.ticketflow.bookingservice.clients.EventServiceClient;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class LegacyBookingController {
    private final EventServiceClient events;

    public LegacyBookingController(EventServiceClient events) {
        this.events = events;
    }

    @PostMapping("/api/bookings/{eventId}")
    public void validate(@PathVariable Long eventId) {
        events.validateLegacyEvent(eventId);
    }
}
