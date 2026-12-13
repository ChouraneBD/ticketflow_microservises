package com.ticketflow.event_service.dto;

import com.ticketflow.event_service.entities.Event;
import com.ticketflow.event_service.entities.EventStatus;
import java.time.Instant;
import java.util.List;

public record EventResponse(
        Long id,
        String title,
        String summary,
        String description,
        String organizerId,
        Instant startDate,
        Instant endDate,
        String modalities,
        EventStatus status,
        VenueDto venue,
        CategoryDto category,
        List<TicketTierDto> ticketTiers) {
    public static EventResponse from(Event event) {
        VenueDto venueDto = event.getVenue() == null ? null
                : new VenueDto(
                        event.getVenue().getId(),
                        event.getVenue().getName(),
                        event.getVenue().getCity(),
                        event.getVenue().getAddress(),
                        event.getVenue().getMaxCapacity());
        CategoryDto categoryDto = event.getCategory() == null ? null
                : new CategoryDto(
                        event.getCategory().getId(),
                        event.getCategory().getName(),
                        event.getCategory().getSlug());
        List<TicketTierDto> tierDtos = event.getTicketTiers().stream()
                .map(t -> new TicketTierDto(
                        t.getId(), t.getName(), t.getUnitPrice(), t.getCurrency(),
                        t.getTotalCapacity(), t.getAvailableCapacity(), t.getMaxPerOrder()))
                .toList();

        return new EventResponse(
                event.getId(), event.getTitle(), event.getSummary(), event.getDescription(),
                event.getOrganizerId(), event.getStartDate(), event.getEndDate(),
                event.getModalities(), event.getStatus(), venueDto, categoryDto, tierDtos);
    }
}