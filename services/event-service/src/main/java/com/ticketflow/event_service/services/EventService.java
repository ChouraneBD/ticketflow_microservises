package com.ticketflow.event_service.services;

import com.ticketflow.event_service.dto.EventRequest;
import com.ticketflow.event_service.dto.EventResponse;
import com.ticketflow.event_service.dto.TicketTierDto;
import com.ticketflow.event_service.entities.*;
import com.ticketflow.event_service.exceptions.EventNotFoundException;
import com.ticketflow.event_service.exceptions.InvalidEventRequestException;
import com.ticketflow.event_service.repositories.CategoryRepository;
import com.ticketflow.event_service.repositories.EventRepository;
import com.ticketflow.event_service.repositories.VenueRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class EventService {

    private final EventRepository eventRepository;
    private final VenueRepository venueRepository;
    private final CategoryRepository categoryRepository;

    public List<EventResponse> findAll() {
        return eventRepository.findAll().stream()
                .map(EventResponse::from)
                .toList();
    }

    public EventResponse findById(Long id) {
        Event event = eventRepository.findById(id)
                .orElseThrow(() -> new EventNotFoundException(id));
        return EventResponse.from(event);
    }

    @Transactional
    public EventResponse create(EventRequest request) {
        validateDates(request);

        Venue venue = venueRepository.findById(request.venueId())
                .orElseThrow(() -> new EventNotFoundException("Venue not found with id: " + request.venueId()));

        Category category = categoryRepository.findById(request.categoryId())
                .orElseThrow(() -> new EventNotFoundException("Category not found with id: " + request.categoryId()));

        Event event = Event.builder()
                .title(request.title())
                .summary(request.summary())
                .description(request.description())
                .organizerId(request.organizerId() != null ? request.organizerId() : "demo-organizer")
                .startDate(request.startDate())
                .endDate(request.endDate())
                .modalities(request.modalities())
                .status(EventStatus.DRAFT)
                .venue(venue)
                .category(category)
                .build();

        for (TicketTierDto tierDto : request.ticketTiers()) {
            TicketTier tier = TicketTier.builder()
                    .name(tierDto.name())
                    .unitPrice(tierDto.unitPrice())
                    .currency(tierDto.currency())
                    .totalCapacity(tierDto.totalCapacity())
                    .availableCapacity(tierDto.totalCapacity())
                    .maxPerOrder(tierDto.maxPerOrder())
                    .build();
            event.addTicketTier(tier);
        }

        Event saved = eventRepository.save(event);
        return EventResponse.from(saved);
    }

    @Transactional
    public EventResponse update(Long id, EventRequest request) {
        validateDates(request);

        Event event = eventRepository.findById(id)
                .orElseThrow(() -> new EventNotFoundException(id));

        Venue venue = venueRepository.findById(request.venueId())
                .orElseThrow(() -> new EventNotFoundException("Venue not found with id: " + request.venueId()));

        Category category = categoryRepository.findById(request.categoryId())
                .orElseThrow(() -> new EventNotFoundException("Category not found with id: " + request.categoryId()));

        event.setTitle(request.title());
        event.setSummary(request.summary());
        event.setDescription(request.description());
        event.setStartDate(request.startDate());
        event.setEndDate(request.endDate());
        event.setModalities(request.modalities());
        event.setVenue(venue);
        event.setCategory(category);

        event.getTicketTiers().clear();
        for (TicketTierDto tierDto : request.ticketTiers()) {
            TicketTier tier = TicketTier.builder()
                    .name(tierDto.name())
                    .unitPrice(tierDto.unitPrice())
                    .currency(tierDto.currency())
                    .totalCapacity(tierDto.totalCapacity())
                    .availableCapacity(tierDto.totalCapacity())
                    .maxPerOrder(tierDto.maxPerOrder())
                    .build();
            event.addTicketTier(tier);
        }

        Event updated = eventRepository.save(event);
        return EventResponse.from(updated);
    }

    @Transactional
    public void delete(Long id) {
        if (!eventRepository.existsById(id)) {
            throw new EventNotFoundException(id);
        }
        eventRepository.deleteById(id);
    }

    private void validateDates(EventRequest request) {
        if (!request.endDate().isAfter(request.startDate())) {
            throw new InvalidEventRequestException("End date must be after start date");
        }
    }
}