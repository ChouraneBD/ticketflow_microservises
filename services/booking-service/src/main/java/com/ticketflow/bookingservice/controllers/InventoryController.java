package com.ticketflow.bookingservice.controllers;

import com.ticketflow.bookingservice.entities.Inventory;
import com.ticketflow.bookingservice.service.BookingService;
import jakarta.validation.constraints.Positive;
import java.util.List;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/v1/inventory")
public class InventoryController {

    private final BookingService bookingService;

    public InventoryController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @GetMapping("/events/{eventId}")
    public List<Inventory> forEvent(@PathVariable @Positive Long eventId) {
        return bookingService.inventoryForEvent(eventId);
    }

    @GetMapping("/events/{eventId}/ticket-tiers/{tierId}")
    public Inventory forTier(@PathVariable @Positive Long eventId, @PathVariable @Positive Long tierId) {
        return bookingService.inventoryForTier(eventId, tierId);
    }
}
