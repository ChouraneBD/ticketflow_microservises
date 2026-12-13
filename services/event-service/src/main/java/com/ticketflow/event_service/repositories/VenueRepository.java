package com.ticketflow.event_service.repositories;

import com.ticketflow.event_service.entities.Venue;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VenueRepository extends JpaRepository<Venue, Long> {
}