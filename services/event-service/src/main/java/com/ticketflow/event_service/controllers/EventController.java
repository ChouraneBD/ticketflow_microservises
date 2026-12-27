package com.ticketflow.event_service.controllers;

import com.ticketflow.event_service.dto.EventRequest;
import com.ticketflow.event_service.dto.EventResponse;
import com.ticketflow.event_service.dto.EventSearchCriteria;
import com.ticketflow.event_service.dto.EventUpdateRequest;
import com.ticketflow.event_service.services.EventService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.Instant;

@RestController
@RequestMapping("/api/v1/events")
@RequiredArgsConstructor
public class EventController {

    private final EventService eventService;

    @GetMapping
    public ResponseEntity<Page<EventResponse>> searchPublicEvents(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant endDate,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String venue,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @PageableDefault(size = 10, sort = "startDate") Pageable pageable) {
        EventSearchCriteria criteria = new EventSearchCriteria(
                keyword, startDate, endDate, city, venue, category, minPrice, maxPrice);
        return ResponseEntity.ok(eventService.searchPublicEvents(criteria, pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<EventResponse> getPublicEventById(@PathVariable Long id) {
        return ResponseEntity.ok(eventService.findPublicById(id));
    }

    @PostMapping
    public ResponseEntity<EventResponse> createDraft(@Valid @RequestBody EventRequest request) {
        EventResponse created = eventService.createDraft(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/{id}")
    public ResponseEntity<EventResponse> updateEvent(
            @PathVariable Long id,
            @Valid @RequestBody EventUpdateRequest request,
            @RequestHeader(value = "X-User-Id", defaultValue = "org-demo-1") String userId,
            @RequestHeader(value = "X-User-Role", defaultValue = "ORGANISATEUR") String role) {
        return ResponseEntity.ok(eventService.updateEvent(id, request, userId, role));
    }

    @PostMapping("/{id}/publish")
    public ResponseEntity<EventResponse> publishEvent(
            @PathVariable Long id,
            @RequestHeader(value = "X-User-Id", defaultValue = "org-demo-1") String userId,
            @RequestHeader(value = "X-User-Role", defaultValue = "ORGANISATEUR") String role) {
        return ResponseEntity.ok(eventService.publishEvent(id, userId, role));
    }

    @PostMapping("/{id}/close")
    public ResponseEntity<EventResponse> closeEvent(
            @PathVariable Long id,
            @RequestHeader(value = "X-User-Id", defaultValue = "org-demo-1") String userId,
            @RequestHeader(value = "X-User-Role", defaultValue = "ORGANISATEUR") String role) {
        return ResponseEntity.ok(eventService.closeEvent(id, userId, role));
    }

    @PostMapping("/{id}/archive")
    public ResponseEntity<EventResponse> archiveEvent(
            @PathVariable Long id,
            @RequestHeader(value = "X-User-Id", defaultValue = "org-demo-1") String userId,
            @RequestHeader(value = "X-User-Role", defaultValue = "ORGANISATEUR") String role) {
        return ResponseEntity.ok(eventService.archiveEvent(id, userId, role));
    }
}