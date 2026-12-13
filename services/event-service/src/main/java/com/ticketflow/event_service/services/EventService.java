package com.ticketflow.event_service.services;

import com.ticketflow.event_service.dto.EventRequest;
import com.ticketflow.event_service.dto.EventResponse;
import com.ticketflow.event_service.dto.EventSearchCriteria;
import com.ticketflow.event_service.dto.TicketTierDto;
import com.ticketflow.event_service.entities.Category;
import com.ticketflow.event_service.entities.Event;
import com.ticketflow.event_service.entities.EventStatus;
import com.ticketflow.event_service.entities.TicketTier;
import com.ticketflow.event_service.entities.Venue;
import com.ticketflow.event_service.exceptions.EventNotFoundException;
import com.ticketflow.event_service.exceptions.InvalidEventRequestException;
import com.ticketflow.event_service.repositories.CategoryRepository;
import com.ticketflow.event_service.repositories.EventRepository;
import com.ticketflow.event_service.repositories.EventSpecification;
import com.ticketflow.event_service.repositories.VenueRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class EventService {

    private final EventRepository eventRepository;
    private final VenueRepository venueRepository;
    private final CategoryRepository categoryRepository;

    public Page<EventResponse> searchPublicEvents(EventSearchCriteria criteria, Pageable pageable) {
        validateSearchCriteria(criteria);

        int safePage = Math.max(0, pageable.getPageNumber());
        int safeSize = Math.min(Math.max(1, pageable.getPageSize()), 50);
        Sort sort = pageable.getSort().isSorted()
                ? pageable.getSort()
                : Sort.by(Sort.Direction.ASC, "startDate");
        Pageable boundedPageable = PageRequest.of(safePage, safeSize, sort);

        return eventRepository.findAll(EventSpecification.publicSearch(criteria), boundedPageable)
                .map(EventResponse::from);
    }

    public EventResponse findPublicById(Long id) {
        Event event = eventRepository.findById(id)
                .orElseThrow(() -> new EventNotFoundException(id));

        if (event.getStatus() == EventStatus.DRAFT || event.getStatus() == EventStatus.ARCHIVED) {
            throw new EventNotFoundException(id);
        }

        return EventResponse.from(event);
    }

    @Transactional
    public EventResponse createDraft(EventRequest request) {
        if (request.endDate() != null && request.startDate() != null
                && !request.endDate().isAfter(request.startDate())) {
            throw new InvalidEventRequestException("endDate must be after startDate");
        }

        Venue venue = venueRepository.findById(request.venueId())
                .orElseThrow(() -> new InvalidEventRequestException("Venue not found with id: " + request.venueId()));

        Category category = categoryRepository.findById(request.categoryId())
                .orElseThrow(
                        () -> new InvalidEventRequestException("Category not found with id: " + request.categoryId()));

        int totalRequestedCapacity = request.ticketTiers().stream()
                .mapToInt(TicketTierDto::totalCapacity)
                .sum();

        if (venue.getMaxCapacity() != null && totalRequestedCapacity > venue.getMaxCapacity()) {
            throw new InvalidEventRequestException(
                    "Total ticket capacity (" + totalRequestedCapacity + ") exceeds venue maxCapacity ("
                            + venue.getMaxCapacity() + ")");
        }

        Event event = Event.builder()
                .title(request.title().trim())
                .summary(request.summary())
                .description(request.description())
                .organizerId(request.organizerId())
                .startDate(request.startDate())
                .endDate(request.endDate())
                .modalities(request.modalities())
                .status(EventStatus.DRAFT)
                .venue(venue)
                .category(category)
                .build();

        List<TicketTier> tiers = request.ticketTiers().stream()
                .map(tierDto -> TicketTier.builder()
                        .name(tierDto.name().trim())
                        .unitPrice(tierDto.unitPrice())
                        .currency(tierDto.currency() != null && !tierDto.currency().isBlank()
                                ? tierDto.currency().trim().toUpperCase()
                                : "MAD")
                        .totalCapacity(tierDto.totalCapacity())
                        .availableCapacity(tierDto.totalCapacity())
                        .maxPerOrder(tierDto.maxPerOrder() != null ? tierDto.maxPerOrder() : 10)
                        .event(event)
                        .build())
                .toList();

        event.getTicketTiers().addAll(tiers);

        Event saved = eventRepository.save(event);
        return EventResponse.from(saved);
    }

    private void validateSearchCriteria(EventSearchCriteria criteria) {
        if (criteria == null) {
            return;
        }
        if (criteria.startDate() != null && criteria.endDate() != null
                && criteria.endDate().isBefore(criteria.startDate())) {
            throw new InvalidEventRequestException("endDate must be greater than or equal to startDate");
        }
        if (criteria.minPrice() != null && criteria.minPrice().compareTo(BigDecimal.ZERO) < 0) {
            throw new InvalidEventRequestException("minPrice cannot be negative");
        }
        if (criteria.maxPrice() != null && criteria.maxPrice().compareTo(BigDecimal.ZERO) < 0) {
            throw new InvalidEventRequestException("maxPrice cannot be negative");
        }
        if (criteria.minPrice() != null && criteria.maxPrice() != null
                && criteria.minPrice().compareTo(criteria.maxPrice()) > 0) {
            throw new InvalidEventRequestException("minPrice cannot be greater than maxPrice");
        }
    }
}