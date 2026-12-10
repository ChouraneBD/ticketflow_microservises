package com.ticketflow.customerservice.controllers;

import com.ticketflow.customerservice.clients.BookingServiceClient;
import com.ticketflow.customerservice.service.CustomerService;
import feign.FeignException;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/me/bookings")
public class CustomerBookingsController {
    private final CustomerService customers;
    private final BookingServiceClient bookings;

    public CustomerBookingsController(CustomerService customers, BookingServiceClient bookings) {
        this.customers = customers;
        this.bookings = bookings;
    }

    @GetMapping
    public BookingServiceClient.BookingPage history(@AuthenticationPrincipal Jwt jwt, @RequestParam(defaultValue = "0") @Min(0) int page,
                            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        long id = currentId(jwt);
        try {
            return bookings.history("Bearer " + jwt.getTokenValue(), id, page, size);
        } catch (FeignException failure) {
            throw bookingFailure(failure);
        }
    }

    @GetMapping("/statistics")
    public BookingServiceClient.BookingStatistics statistics(@AuthenticationPrincipal Jwt jwt) {
        long id = currentId(jwt);
        try {
            return bookings.statistics("Bearer " + jwt.getTokenValue(), id);
        } catch (FeignException failure) {
            throw bookingFailure(failure);
        }
    }

    private long currentId(Jwt jwt) {
        return customers.getOrProvisionProfile(jwt.getSubject(), jwt.getClaimAsString("email"),
                jwt.getClaimAsString("given_name"), jwt.getClaimAsString("family_name")).getId();
    }

    private static ResponseStatusException bookingFailure(FeignException failure) {
        return failure.status() == 403 ? new ResponseStatusException(HttpStatus.FORBIDDEN)
                : new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Booking Service unavailable");
    }
}
