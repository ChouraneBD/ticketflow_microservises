package com.ticketflow.ticketservice.controller;

import com.ticketflow.ticketservice.repository.TicketRepository;

import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/demo/tickets")
@Profile("standalone & demo & !prod & !production")
public class TicketDemoController {

    private final TicketRepository repository;

    public TicketDemoController(
            TicketRepository repository) {

        this.repository = repository;
    }

    @GetMapping("/{reference}")
    public Map<String, Object> getTickets(
            @PathVariable String reference) {

        var tickets =
            repository.findByBookingReference(reference);

        long distinctCodes = tickets.stream()
            .map(ticket -> ticket.ticketCode)
            .distinct()
            .count();

        long published = tickets.stream()
            .filter(ticket -> ticket.issuedPublished)
            .count();

        return Map.of(
            "bookingReference", reference,
            "totalTickets", tickets.size(),
            "distinctCodes", distinctCodes,
            "publishedTickets", published
        );
    }
}
