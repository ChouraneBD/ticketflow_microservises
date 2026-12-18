package com.ticketflow.paymentservice.service;

import com.ticketflow.paymentservice.adapter.PaymentProviderAdapter;
import com.ticketflow.paymentservice.entity.PaymentAttempt;
import com.ticketflow.paymentservice.enums.*;
import com.ticketflow.paymentservice.repository.PaymentRepository;

import org.springframework.stereotype.Service;
import org.springframework.context.annotation.Profile;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.util.UUID;

@Service
@Profile("standalone & demo & !prod & !production")
public class PaymentService {

    private final PaymentRepository repository;
    private final PaymentProviderAdapter adapter;

    public PaymentService(
            PaymentRepository repository,
            PaymentProviderAdapter adapter) {
        this.repository = repository;
        this.adapter = adapter;
    }

    public synchronized PaymentAttempt create(
            String reference,
            String customerId,
            BigDecimal amount,
            String currency,
            String key) {

        var existing = repository
            .findByCustomerIdAndIdempotencyKey(customerId, key);

        if (existing.isPresent()) {
            PaymentAttempt payment = existing.get();

            if (!payment.bookingReference.equals(reference)
                || payment.amount.compareTo(amount) != 0
                || !payment.currency.equals(currency)) {
                throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Idempotency key already used");
            }

            return payment;
        }

        PaymentAttempt payment = new PaymentAttempt();

        payment.bookingReference = reference;
        payment.customerId = customerId;
        payment.amount = amount;
        payment.currency = currency;
        payment.idempotencyKey = key;
        payment.status = PaymentStatus.PENDING;

        return repository.saveAndFlush(payment);
    }

    public synchronized PaymentAttempt simulate(
            UUID id, String customerId, PaymentOutcome outcome) {

        PaymentAttempt payment = repository
            .findByIdAndCustomerId(id, customerId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Payment not found"));

        PaymentStatus target = adapter.simulate(outcome);

        if (payment.status == target) {
            return payment;
        }

        if (payment.status != PaymentStatus.PENDING) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT, "Payment already processed");
        }

        payment.status = target;

        return repository.saveAndFlush(payment);
    }
}
