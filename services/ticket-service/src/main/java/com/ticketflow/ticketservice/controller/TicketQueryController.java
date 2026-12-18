package com.ticketflow.ticketservice.controller;

import com.ticketflow.ticketservice.entity.Ticket;
import com.ticketflow.ticketservice.repository.TicketRepository;

import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class TicketQueryController {

    private final TicketRepository repository;
    private final Environment environment;

    public TicketQueryController(
            TicketRepository repository,
            Environment environment) {

        this.repository = repository;
        this.environment = environment;
    }

    public record TicketResponse(
        UUID id,
        String bookingReference,
        String eventId,
        String ticketTierId,
        String ticketCode,
        String status,
        Instant issuedAt
    ) {}

    private TicketResponse toResponse(Ticket ticket) {

        return new TicketResponse(
            ticket.id,
            ticket.bookingReference,
            ticket.eventId,
            ticket.ticketTierId,
            ticket.ticketCode,
            ticket.status.name(),
            ticket.issuedAt
        );
    }

    private String resolveCustomer(
            Jwt jwt, String testCustomer) {

        boolean localDemo = environment.acceptsProfiles(
            Profiles.of(
                "standalone & demo & !prod & !production"
            )
        );

        if (localDemo) {

            if (testCustomer != null
                    && !testCustomer.isBlank()) {
                return testCustomer;
            }

        } else if (jwt != null
                && jwt.getSubject() != null
                && !jwt.getSubject().isBlank()) {

            return jwt.getSubject();
        }

        throw new ResponseStatusException(
            HttpStatus.UNAUTHORIZED,
            "Authentication required"
        );
    }

    @GetMapping("/me/tickets")
    public List<TicketResponse> getMyTickets(
            @AuthenticationPrincipal Jwt jwt,
            @RequestHeader(
                value = "X-Test-Customer-Id",
                required = false
            ) String testCustomer) {

        String customerId =
            resolveCustomer(jwt, testCustomer);

        return repository.findByCustomerId(customerId)
            .stream()
            .map(this::toResponse)
            .toList();
    }

    @GetMapping("/me/bookings/{reference}/tickets")
    public List<TicketResponse> getBookingTickets(
            @PathVariable String reference,
            @AuthenticationPrincipal Jwt jwt,
            @RequestHeader(
                value = "X-Test-Customer-Id",
                required = false
            ) String testCustomer) {

        String customerId =
            resolveCustomer(jwt, testCustomer);

        var tickets = repository
            .findByBookingReference(reference)
            .stream()
            .filter(ticket ->
                customerId.equals(ticket.customerId))
            .map(this::toResponse)
            .toList();

        if (tickets.isEmpty()) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Tickets not found"
            );
        }

        return tickets;
    }

    @GetMapping("/tickets/{ticketCode}/status")
    public Map<String, Object> checkStatus(
            @PathVariable String ticketCode) {

        Ticket ticket = repository
            .findByTicketCode(ticketCode)
            .orElseThrow(() ->
                new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Ticket not found"
                )
            );

        return Map.of(
            "status", ticket.status.name(),
            "valid", ticket.status.name().equals("VALID")
        );
    }
}
