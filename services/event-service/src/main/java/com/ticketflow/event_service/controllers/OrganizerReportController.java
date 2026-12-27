package com.ticketflow.event_service.controllers;

import com.ticketflow.event_service.dto.OrganizerReportResponse;
import com.ticketflow.event_service.services.EventService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/organizer/reports")
public class OrganizerReportController {

    private final EventService eventService;

    public OrganizerReportController(EventService eventService) {
        this.eventService = eventService;
    }

    @GetMapping
    public ResponseEntity<OrganizerReportResponse> getReports(
            @RequestHeader(value = "X-User-Id", defaultValue = "org-demo-1") String userId,
            @RequestHeader(value = "X-User-Role", defaultValue = "ORGANISATEUR") String role) {
        return ResponseEntity.ok(eventService.getOrganizerReports(userId, role));
    }
}