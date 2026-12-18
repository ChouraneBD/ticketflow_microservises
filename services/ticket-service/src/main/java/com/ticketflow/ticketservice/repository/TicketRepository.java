package com.ticketflow.ticketservice.repository;

import com.ticketflow.ticketservice.entity.Ticket;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TicketRepository
        extends JpaRepository<Ticket, UUID> {

    List<Ticket> findByBookingReference(String reference);

    List<Ticket> findByCustomerId(String customerId);

    Optional<Ticket> findByTicketCode(String ticketCode);

    List<Ticket>
        findTop20ByIssuedPublishedFalseOrderByIssuedAtAsc();
}
