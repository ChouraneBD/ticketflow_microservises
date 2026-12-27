package com.ticketflow.event_service.services;

import com.ticketflow.event_service.dto.EventRequest;
import com.ticketflow.event_service.dto.EventResponse;
import com.ticketflow.event_service.dto.EventSearchCriteria;
import com.ticketflow.event_service.dto.EventUpdateRequest;
import com.ticketflow.event_service.dto.OrganizerReportResponse;
import com.ticketflow.event_service.dto.StockItemRequest;
import com.ticketflow.event_service.dto.StockReservationRequest;
import com.ticketflow.event_service.dto.StockReservationResponse;
import com.ticketflow.event_service.dto.TicketTierDto;
import com.ticketflow.event_service.entities.Category;
import com.ticketflow.event_service.entities.Event;
import com.ticketflow.event_service.entities.EventStatus;
import com.ticketflow.event_service.entities.TicketTier;
import com.ticketflow.event_service.entities.Venue;
import com.ticketflow.event_service.exceptions.EventConflictException;
import com.ticketflow.event_service.exceptions.EventForbiddenException;
import com.ticketflow.event_service.exceptions.EventNotFoundException;
import com.ticketflow.event_service.exceptions.InvalidEventRequestException;
import com.ticketflow.event_service.kafka.EventCatalogPublisher;
import com.ticketflow.event_service.repositories.CategoryRepository;
import com.ticketflow.event_service.repositories.EventRepository;
import com.ticketflow.event_service.repositories.EventSpecification;
import com.ticketflow.event_service.repositories.TicketTierRepository;
import com.ticketflow.event_service.repositories.VenueRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class EventService {

    private final EventRepository eventRepository;
    private final VenueRepository venueRepository;
    private final CategoryRepository categoryRepository;
    private final TicketTierRepository ticketTierRepository;
    private final EventCatalogPublisher eventCatalogPublisher;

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

    @Transactional
    public EventResponse updateEvent(Long id, EventUpdateRequest request, String userId, String role) {
        Event event = eventRepository.findById(id)
                .orElseThrow(() -> new EventNotFoundException(id));

        verifyOwnerOrAdmin(event, userId, role);

        if (event.getStatus() == EventStatus.ARCHIVED) {
            throw new EventConflictException("Cannot update an ARCHIVED event");
        }
        if (request.endDate() != null && request.startDate() != null
                && !request.endDate().isAfter(request.startDate())) {
            throw new InvalidEventRequestException("endDate must be after startDate");
        }

        Venue venue = venueRepository.findById(request.venueId())
                .orElseThrow(() -> new InvalidEventRequestException("Venue not found with id: " + request.venueId()));
        Category category = categoryRepository.findById(request.categoryId())
                .orElseThrow(
                        () -> new InvalidEventRequestException("Category not found with id: " + request.categoryId()));

        event.setTitle(request.title().trim());
        event.setSummary(request.summary());
        event.setDescription(request.description());
        event.setStartDate(request.startDate());
        event.setEndDate(request.endDate());
        event.setModalities(request.modalities());
        event.setVenue(venue);
        event.setCategory(category);

        if (request.ticketTiers() != null) {
            Map<Long, TicketTier> existingById = event.getTicketTiers().stream()
                    .filter(t -> t.getId() != null)
                    .collect(Collectors.toMap(TicketTier::getId, Function.identity()));

            for (EventUpdateRequest.TierUpdate tierUpdate : request.ticketTiers()) {
                if (tierUpdate.id() != null && existingById.containsKey(tierUpdate.id())) {
                    TicketTier existing = existingById.get(tierUpdate.id());
                    int alreadyReserved = existing.getTotalCapacity() - existing.getAvailableCapacity();
                    if (tierUpdate.totalCapacity() < alreadyReserved) {
                        throw new EventConflictException(
                                "Cannot reduce capacity of tier '" + existing.getName()
                                        + "' below already reserved count (" + alreadyReserved + ")");
                    }
                    existing.setName(tierUpdate.name().trim());
                    existing.setUnitPrice(tierUpdate.unitPrice());
                    if (tierUpdate.currency() != null && !tierUpdate.currency().isBlank()) {
                        existing.setCurrency(tierUpdate.currency().trim().toUpperCase());
                    }
                    existing.setTotalCapacity(tierUpdate.totalCapacity());
                    existing.setAvailableCapacity(tierUpdate.totalCapacity() - alreadyReserved);
                    existing.setMaxPerOrder(tierUpdate.maxPerOrder());
                } else {
                    TicketTier newTier = TicketTier.builder()
                            .name(tierUpdate.name().trim())
                            .unitPrice(tierUpdate.unitPrice())
                            .currency(tierUpdate.currency() != null && !tierUpdate.currency().isBlank()
                                    ? tierUpdate.currency().trim().toUpperCase()
                                    : "MAD")
                            .totalCapacity(tierUpdate.totalCapacity())
                            .availableCapacity(tierUpdate.totalCapacity())
                            .maxPerOrder(tierUpdate.maxPerOrder())
                            .event(event)
                            .build();
                    event.getTicketTiers().add(newTier);
                }
            }
        }

        int totalCapacity = event.getTicketTiers().stream()
                .mapToInt(TicketTier::getTotalCapacity)
                .sum();
        if (venue.getMaxCapacity() != null && totalCapacity > venue.getMaxCapacity()) {
            throw new InvalidEventRequestException(
                    "Total ticket capacity (" + totalCapacity + ") exceeds venue maxCapacity ("
                            + venue.getMaxCapacity() + ")");
        }

        return EventResponse.from(eventRepository.save(event));
    }

    @Transactional
    public EventResponse publishEvent(Long id, String userId, String role) {
        Event event = eventRepository.findById(id)
                .orElseThrow(() -> new EventNotFoundException(id));
        verifyOwnerOrAdmin(event, userId, role);

        if (event.getStatus() != EventStatus.DRAFT) {
            throw new EventConflictException("Only DRAFT events can be published (current: " + event.getStatus() + ")");
        }
        event.setStatus(EventStatus.PUBLISHED);
        Event saved = eventRepository.save(event);
        eventCatalogPublisher.publishEventPublished(saved, null);
        return EventResponse.from(saved);
    }

    @Transactional
    public EventResponse closeEvent(Long id, String userId, String role) {
        Event event = eventRepository.findById(id)
                .orElseThrow(() -> new EventNotFoundException(id));
        verifyOwnerOrAdmin(event, userId, role);

        if (event.getStatus() != EventStatus.PUBLISHED) {
            throw new EventConflictException(
                    "Only PUBLISHED events can be closed (current: " + event.getStatus() + ")");
        }
        event.setStatus(EventStatus.CLOSED);
        Event saved = eventRepository.save(event);
        eventCatalogPublisher.publishEventClosed(saved, null);
        return EventResponse.from(saved);
    }

    @Transactional
    public EventResponse archiveEvent(Long id, String userId, String role) {
        Event event = eventRepository.findById(id)
                .orElseThrow(() -> new EventNotFoundException(id));
        verifyOwnerOrAdmin(event, userId, role);

        if (event.getStatus() != EventStatus.DRAFT && event.getStatus() != EventStatus.CLOSED) {
            throw new EventConflictException(
                    "Only DRAFT or CLOSED events can be archived (current: " + event.getStatus() + ")");
        }
        event.setStatus(EventStatus.ARCHIVED);
        return EventResponse.from(eventRepository.save(event));
    }

    @Transactional
    public StockReservationResponse reserveStock(Long eventId, StockReservationRequest request) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new EventNotFoundException(eventId));

        if (event.getStatus() != EventStatus.PUBLISHED) {
            throw new EventConflictException("Cannot reserve stock for event in status: " + event.getStatus());
        }

        List<TicketTierDto> updated = new ArrayList<>();
        for (StockItemRequest item : request.items()) {
            TicketTier tier = ticketTierRepository.findByIdAndEventIdForUpdate(item.ticketTierId(), eventId)
                    .orElseThrow(() -> new EventNotFoundException(item.ticketTierId()));

            if (tier.getMaxPerOrder() != null && item.quantity() > tier.getMaxPerOrder()) {
                throw new EventConflictException(
                        "Requested quantity " + item.quantity() + " exceeds maxPerOrder " + tier.getMaxPerOrder()
                                + " for tier " + tier.getName());
            }

            if (tier.getAvailableCapacity() < item.quantity()) {
                throw new EventConflictException(
                        "Insufficient stock for tier " + tier.getName()
                                + " (available: " + tier.getAvailableCapacity()
                                + ", requested: " + item.quantity() + ")");
            }

            tier.setAvailableCapacity(tier.getAvailableCapacity() - item.quantity());
            TicketTier saved = ticketTierRepository.save(tier);
            updated.add(TicketTierDto.fromEntity(saved));
        }

        return new StockReservationResponse(eventId, request.bookingReference(), "RESERVED", updated);
    }

    @Transactional
    public StockReservationResponse releaseStock(Long eventId, StockReservationRequest request) {
        eventRepository.findById(eventId)
                .orElseThrow(() -> new EventNotFoundException(eventId));

        List<TicketTierDto> updated = new ArrayList<>();
        for (StockItemRequest item : request.items()) {
            TicketTier tier = ticketTierRepository.findByIdAndEventIdForUpdate(item.ticketTierId(), eventId)
                    .orElseThrow(() -> new EventNotFoundException(item.ticketTierId()));

            int newAvailable = Math.min(tier.getTotalCapacity(), tier.getAvailableCapacity() + item.quantity());
            tier.setAvailableCapacity(newAvailable);
            TicketTier saved = ticketTierRepository.save(tier);
            updated.add(TicketTierDto.fromEntity(saved));
        }

        return new StockReservationResponse(eventId, request.bookingReference(), "RELEASED", updated);
    }

    public OrganizerReportResponse getOrganizerReports(String userId, String role) {
        boolean isAdmin = "ADMIN".equalsIgnoreCase(role);
        List<Event> events = isAdmin
                ? eventRepository.findAll()
                : eventRepository.findAll().stream()
                        .filter(e -> userId.equals(e.getOrganizerId()))
                        .toList();

        List<OrganizerReportResponse.EventSummary> summaries = events.stream()
                .map(event -> {
                    int totalCapacity = 0;
                    int availableCapacity = 0;
                    BigDecimal revenue = BigDecimal.ZERO;
                    String currency = "MAD";

                    for (TicketTier tier : event.getTicketTiers()) {
                        totalCapacity += tier.getTotalCapacity();
                        availableCapacity += tier.getAvailableCapacity();
                        int reserved = tier.getTotalCapacity() - tier.getAvailableCapacity();
                        if (tier.getUnitPrice() != null) {
                            revenue = revenue.add(tier.getUnitPrice().multiply(BigDecimal.valueOf(reserved)));
                        }
                        if (tier.getCurrency() != null && !tier.getCurrency().isBlank()) {
                            currency = tier.getCurrency();
                        }
                    }

                    int reservedSeats = totalCapacity - availableCapacity;
                    double fillRate = totalCapacity == 0
                            ? 0.0
                            : Math.round((reservedSeats * 10000.0) / totalCapacity) / 100.0;

                    return new OrganizerReportResponse.EventSummary(
                            event.getId(),
                            event.getTitle(),
                            event.getStatus(),
                            totalCapacity,
                            reservedSeats,
                            availableCapacity,
                            fillRate,
                            revenue,
                            currency);
                })
                .toList();

        return new OrganizerReportResponse(
                Instant.now(),
                isAdmin ? "ALL" : userId,
                summaries.size(),
                summaries);
    }

    private void verifyOwnerOrAdmin(Event event, String userId, String role) {
        if ("ADMIN".equalsIgnoreCase(role)) {
            return;
        }
        if (event.getOrganizerId() == null || !event.getOrganizerId().equals(userId)) {
            throw new EventForbiddenException("You are not allowed to manage event " + event.getId());
        }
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