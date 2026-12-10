package com.ticketflow.eventservice.repos;

import com.ticketflow.eventservice.entities.TicketTier;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TicketTierRepo extends JpaRepository<TicketTier, Long> {

    @EntityGraph(attributePaths = "event")
    List<TicketTier> findByEventIdOrderById(Long eventId);

    @EntityGraph(attributePaths = "event")
    Optional<TicketTier> findByIdAndEventId(Long id, Long eventId);
}
