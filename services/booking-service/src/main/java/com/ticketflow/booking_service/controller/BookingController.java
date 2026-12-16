package com.ticketflow.booking_service.controller;

import com.ticketflow.booking_service.dto.BookingCreateRequest;
import com.ticketflow.booking_service.dto.BookingResponse;
import com.ticketflow.booking_service.service.BookingService;
import jakarta.validation.Valid;
import java.security.Principal;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.util.UriComponentsBuilder;
import java.net.URI;

@RestController
@RequestMapping("/api/v1/bookings")
public class BookingController {

    private final BookingService service;

    public BookingController(BookingService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<BookingResponse> create(
            @Valid @RequestBody BookingCreateRequest request,
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            Principal principal,
            UriComponentsBuilder uriBuilder) {

        String customerId = extractCustomerId(principal);
        BookingResponse response = service.create(request, customerId, idempotencyKey);
        URI location = uriBuilder.path("/api/v1/bookings/{reference}").buildAndExpand(response.reference()).toUri();
        return ResponseEntity.created(location).body(response);
    }

    @GetMapping("/me/bookings")
    public Page<BookingResponse> mine(
            Principal principal,
            @PageableDefault(size = 20, sort = "createdAt", direction = org.springframework.data.domain.Sort.Direction.DESC) Pageable pageable) {
        return service.mine(extractCustomerId(principal), pageable);
    }

    @GetMapping("/me/bookings/{ref}")
    public BookingResponse get(@PathVariable String ref, Principal principal) {
        return service.getMine(ref, extractCustomerId(principal));
    }

    @PostMapping("/me/bookings/{ref}/cancel")
    public BookingResponse cancel(@PathVariable String ref, Principal principal) {
        return service.cancel(ref, extractCustomerId(principal));
    }

    private String extractCustomerId(Principal principal) {
        if (principal == null) {
            throw new com.ticketflow.booking_service.exception.BookingException(HttpStatus.UNAUTHORIZED, "Authentication is required");
        }
        return principal.getName();
    }
}
