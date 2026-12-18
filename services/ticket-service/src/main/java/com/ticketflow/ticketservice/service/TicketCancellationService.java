package com.ticketflow.ticketservice.service;

import com.ticketflow.ticketservice.enums.TicketStatus;
import com.ticketflow.ticketservice.repository.TicketRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TicketCancellationService {

    private final TicketRepository repository;

    public TicketCancellationService(
            TicketRepository repository) {

        this.repository = repository;
    }

    @Transactional
    public int cancelTickets(
            String bookingReference) {

        if (bookingReference == null
                || bookingReference.isBlank()) {

            throw new IllegalArgumentException(
                "Invalid booking reference"
            );
        }

        var tickets = repository
            .findByBookingReference(bookingReference);

        int cancelled = 0;

        for (var ticket : tickets) {

            if (ticket.status != TicketStatus.CANCELLED) {

                ticket.status = TicketStatus.CANCELLED;
                cancelled++;
            }
        }

        repository.saveAllAndFlush(tickets);

        return cancelled;
    }
}
