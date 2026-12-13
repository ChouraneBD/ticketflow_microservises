package com.ticketflow.event_service.repositories;

import com.ticketflow.event_service.entities.TicketTier;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface TicketTierRepository extends JpaRepository<TicketTier, Long> {
    List<TicketTier> findByEventId(Long eventId);
}