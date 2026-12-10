package com.ticketflow.eventservice.dto.response;

import com.ticketflow.eventservice.entities.Event;
import com.ticketflow.eventservice.entities.EventStatus;
import java.time.Instant;
import java.util.List;

public record EventResponse(
        Long id,
        String title,
        String description,
        Instant startDateTime,
        Instant endDateTime,
        String imageUrl,
        EventStatus status,
        VenueResponse venue,
        CategoryResponse category,
        int capacity,
        List<TicketTierResponse> ticketTiers,
        Instant createdAt,
        Instant updatedAt) {

    public static EventResponse from(Event event) {
        return new EventResponse(event.getId(), event.getTitle(), event.getDescription(),
                event.getStartDateTime(), event.getEndDateTime(), event.getImageUrl(), event.getStatus(),
                VenueResponse.from(event.getVenue()), CategoryResponse.from(event.getCategory()),
                event.getCapacity(), event.getTicketTiers().stream().map(TicketTierResponse::from).toList(),
                event.getCreatedAt(), event.getUpdatedAt());
    }
}
