package com.ticketflow.ticketservice;

import com.ticketflow.ticketservice.entity.Ticket;
import com.ticketflow.ticketservice.enums.TicketStatus;
import com.ticketflow.ticketservice.repository.TicketRepository;
import com.ticketflow.ticketservice.service.TicketService;
import com.ticketflow.ticketservice.service.TicketCancellationService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class TicketServiceTest {

    private TicketRepository repository;
    private TicketService service;

    @BeforeEach
    void setup() {
        repository = mock(TicketRepository.class);
        service = new TicketService(repository);
    }

    @Test
    void issueTwoUniqueTickets() {
        when(repository.findByBookingReference("BK-001"))
            .thenReturn(List.of());

        when(repository.saveAllAndFlush(anyList()))
            .thenAnswer(i -> i.getArgument(0));

        var tickets = service.issueTickets(
            "BK-001", "client-001", "event-001", "trace-001",
            List.of(new TicketService.BookingLine("VIP", 2)));

        assertEquals(2, tickets.size());

        assertNotEquals(
            tickets.get(0).ticketCode,
            tickets.get(1).ticketCode);

        assertEquals(TicketStatus.VALID,
            tickets.get(0).status);
    }

    @Test
    void duplicateBookingDoesNotIssueAgain() {
        var ticket = new Ticket();
        ticket.customerId = "client-001";
        ticket.eventId = "event-001";
        ticket.ticketTierId = "VIP";

        when(repository.findByBookingReference("BK-001"))
            .thenReturn(List.of(ticket));

        var result = service.issueTickets(
            "BK-001", "client-001", "event-001", "trace-001",
            List.of(new TicketService.BookingLine("VIP", 1)));

        assertEquals(1, result.size());
        assertSame(ticket, result.get(0));

        verify(repository, never()).saveAllAndFlush(anyList());
    }

    @Test
    void rejectInvalidQuantity() {
        assertThrows(IllegalArgumentException.class,
            () -> service.issueTickets(
                "BK-001", "client-001", "event-001", "trace-001",
                List.of(new TicketService.BookingLine("VIP", 0))));
    }

    @Test
    void cancelBookingTickets() {
        var ticket = new Ticket();

        when(repository.findByBookingReference("BK-001"))
            .thenReturn(List.of(ticket));

        var cancellation =
            new TicketCancellationService(repository);

        assertEquals(1, cancellation.cancelTickets("BK-001"));
        assertEquals(TicketStatus.CANCELLED, ticket.status);
    }

    @Test
    void cancellationIsIdempotent() {
        var ticket = new Ticket();
        ticket.status = TicketStatus.CANCELLED;

        when(repository.findByBookingReference("BK-001"))
            .thenReturn(List.of(ticket));

        var cancellation =
            new TicketCancellationService(repository);

        assertEquals(0, cancellation.cancelTickets("BK-001"));
    }
}
