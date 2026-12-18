package com.ticketflow.ticketservice.service;

import com.ticketflow.ticketservice.entity.Ticket;
import com.ticketflow.ticketservice.repository.TicketRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.*;

@Service
public class TicketService {

    private final TicketRepository repository;

    private final SecureRandom random = new SecureRandom();

    public TicketService(TicketRepository repository) {
        this.repository = repository;
    }

    public record BookingLine(
        String ticketTierId,
        int quantity
    ) {}

    private String generateSecureCode() {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);

        return Base64.getUrlEncoder()
            .withoutPadding()
            .encodeToString(bytes);
    }

    @Transactional
    public List<Ticket> issueTickets(
            String reference,
            String customerId,
            String eventId,
            String correlationId,
            List<BookingLine> lines) {

        if (reference == null || reference.isBlank()
                || customerId == null || customerId.isBlank()
                || eventId == null || eventId.isBlank()
                || correlationId == null || correlationId.isBlank()
                || lines == null || lines.isEmpty()) {

            throw new IllegalArgumentException(
                "Invalid booking confirmation");
        }

        Map<String, Integer> quantities = new HashMap<>();

        for (BookingLine line : lines) {

            if (line == null
                    || line.ticketTierId() == null
                    || line.ticketTierId().isBlank()
                    || line.quantity() <= 0
                    || line.quantity() > 100) {

                throw new IllegalArgumentException(
                    "Invalid booking line");
            }

            if (quantities.putIfAbsent(
                    line.ticketTierId(),
                    line.quantity()) != null) {

                throw new IllegalArgumentException(
                    "Duplicate ticket tier");
            }
        }

        long total = quantities.values()
            .stream()
            .mapToLong(Integer::longValue)
            .sum();

        if (total > 100) {
            throw new IllegalArgumentException(
                "Too many tickets");
        }

        List<Ticket> existing =
            repository.findByBookingReference(reference);

        if (!existing.isEmpty()) {

            Map<String, Integer> previous = new HashMap<>();

            for (Ticket ticket : existing) {

                if (!customerId.equals(ticket.customerId)
                        || !eventId.equals(ticket.eventId)) {

                    throw new IllegalStateException(
                        "Conflicting booking");
                }

                previous.merge(
                    ticket.ticketTierId, 1, Integer::sum);
            }

            if (!previous.equals(quantities)) {
                throw new IllegalStateException(
                    "Conflicting quantities");
            }

            return existing;
        }

        List<Ticket> tickets = new ArrayList<>();

        for (BookingLine line : lines) {

            for (int i = 1; i <= line.quantity(); i++) {

                Ticket ticket = new Ticket();

                ticket.bookingReference = reference;
                ticket.customerId = customerId;
                ticket.eventId = eventId;
                ticket.ticketTierId = line.ticketTierId();
                ticket.unitNumber = i;
                ticket.correlationId = correlationId;
                ticket.ticketCode = generateSecureCode();

                tickets.add(ticket);
            }
        }

        return repository.saveAllAndFlush(tickets);
    }
}
