package com.ticketflow.event_service.controllers;

import com.ticketflow.event_service.dto.StockReservationRequest;
import com.ticketflow.event_service.dto.StockReservationResponse;
import com.ticketflow.event_service.services.EventService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/internal/events")
@RequiredArgsConstructor
public class InternalEventController {

    private final EventService eventService;

    @PostMapping("/{eventId}/reserve")
    public ResponseEntity<StockReservationResponse> reserveStock(
            @PathVariable Long eventId,
            @Valid @RequestBody StockReservationRequest request) {
        return ResponseEntity.ok(eventService.reserveStock(eventId, request));
    }

    @PostMapping("/{eventId}/release")
    public ResponseEntity<StockReservationResponse> releaseStock(
            @PathVariable Long eventId,
            @Valid @RequestBody StockReservationRequest request) {
        return ResponseEntity.ok(eventService.releaseStock(eventId, request));
    }
}