package com.ticketflow.paymentservice.controller;

import com.ticketflow.paymentservice.entity.PaymentAttempt;
import com.ticketflow.paymentservice.enums.PaymentOutcome;
import com.ticketflow.paymentservice.service.PaymentService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/payments")
@Profile("standalone & demo & !prod & !production")
public class PaymentController {

    private final PaymentService service;

    public PaymentController(PaymentService service) {
        this.service = service;
    }

    public record PaymentRequest(
        @NotBlank String bookingReference,
        @NotNull @DecimalMin("0.01")
        @Digits(integer = 17, fraction = 2) BigDecimal amount,
        @NotBlank @Pattern(regexp = "[A-Z]{3}") String currency
    ) {}

    public record SimulationRequest(
        @NotNull PaymentOutcome outcome
    ) {}

    @PostMapping
    public PaymentAttempt create(
            @RequestHeader("Idempotency-Key") String key,
            @RequestHeader("X-Test-Customer-Id") String customer,
            @Valid @RequestBody PaymentRequest request) {

        if (key.isBlank() || customer.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }

        return service.create(
            request.bookingReference(),
            customer,
            request.amount(),
            request.currency(),
            key
        );
    }

    @PostMapping("/{id}/simulate")
    public PaymentAttempt simulate(
            @PathVariable UUID id,
            @RequestHeader("X-Test-Customer-Id") String customer,
            @Valid @RequestBody SimulationRequest request) {

        return service.simulate(id, customer, request.outcome());
    }
}
