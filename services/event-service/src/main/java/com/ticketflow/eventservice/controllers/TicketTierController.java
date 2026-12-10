package com.ticketflow.eventservice.controllers;

import com.ticketflow.eventservice.dto.request.TicketTierRequest;
import com.ticketflow.eventservice.dto.response.TicketTierResponse;
import com.ticketflow.eventservice.service.TicketTierService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api/v1")
public class TicketTierController {

    private final TicketTierService service;

    public TicketTierController(TicketTierService service) {
        this.service = service;
    }

    @GetMapping("/events/{eventId}/ticket-tiers")
    public List<TicketTierResponse> listPublic(@PathVariable Long eventId) {
        return service.listPublic(eventId).stream().map(TicketTierResponse::from).toList();
    }

    @PostMapping("/events/{eventId}/ticket-tiers")
    public ResponseEntity<TicketTierResponse> create(@PathVariable Long eventId,
                                                     @Valid @RequestBody TicketTierRequest request) {
        TicketTierResponse response = TicketTierResponse.from(service.create(eventId, request));
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}")
                .buildAndExpand(response.id()).toUri();
        return ResponseEntity.created(location).body(response);
    }

    @GetMapping("/events/{eventId}/ticket-tiers/{tierId}")
    public TicketTierResponse getForPublishedEvent(@PathVariable Long eventId, @PathVariable Long tierId) {
        return TicketTierResponse.from(service.getPublished(eventId, tierId));
    }

    @GetMapping("/ticket-tiers/{id}")
    public TicketTierResponse get(@PathVariable Long id) {
        var tier = service.getById(id);
        return TicketTierResponse.from(tier);
    }

    @PutMapping("/ticket-tiers/{id}")
    public TicketTierResponse update(@PathVariable Long id, @Valid @RequestBody TicketTierRequest request) {
        return TicketTierResponse.from(service.update(id, request));
    }

    @DeleteMapping("/ticket-tiers/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
