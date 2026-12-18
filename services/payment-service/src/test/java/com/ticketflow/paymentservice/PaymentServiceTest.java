package com.ticketflow.paymentservice;

import com.ticketflow.paymentservice.adapter.SimulatedPaymentAdapter;
import com.ticketflow.paymentservice.entity.PaymentAttempt;
import com.ticketflow.paymentservice.enums.*;
import com.ticketflow.paymentservice.repository.PaymentRepository;
import com.ticketflow.paymentservice.service.PaymentService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PaymentServiceTest {

    private PaymentRepository repository;
    private PaymentService service;

    @BeforeEach
    void setup() {
        repository = mock(PaymentRepository.class);
        service = new PaymentService(
            repository, new SimulatedPaymentAdapter());
    }

    @Test
    void createPayment() {
        when(repository.saveAndFlush(any(PaymentAttempt.class)))
            .thenAnswer(i -> i.getArgument(0));

        var payment = service.create(
            "BK-001", "client-001",
            new BigDecimal("100"), "MAD", "key-001");

        assertEquals(PaymentStatus.PENDING, payment.status);
        assertEquals("BK-001", payment.bookingReference);
    }

    @Test
    void duplicatePaymentReturnsExisting() {
        var payment = new PaymentAttempt();
        payment.bookingReference = "BK-001";
        payment.amount = new BigDecimal("100");
        payment.currency = "MAD";

        when(repository.findByCustomerIdAndIdempotencyKey(
            "client-001", "key-001"))
            .thenReturn(Optional.of(payment));

        var result = service.create(
            "BK-001", "client-001",
            new BigDecimal("100"), "MAD", "key-001");

        assertSame(payment, result);
        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    void paymentSuccess() {
        var payment = new PaymentAttempt();
        payment.id = UUID.randomUUID();

        when(repository.findByIdAndCustomerId(
            payment.id, "client-001"))
            .thenReturn(Optional.of(payment));

        when(repository.saveAndFlush(any(PaymentAttempt.class)))
            .thenAnswer(i -> i.getArgument(0));

        var result = service.simulate(
            payment.id, "client-001", PaymentOutcome.SUCCESS);

        assertEquals(PaymentStatus.SUCCEEDED, result.status);
    }

    @Test
    void paymentOutcomes() {
        var adapter = new SimulatedPaymentAdapter();

        assertEquals(PaymentStatus.SUCCEEDED,
            adapter.simulate(PaymentOutcome.SUCCESS));

        assertEquals(PaymentStatus.FAILED,
            adapter.simulate(PaymentOutcome.FAILURE));

        assertEquals(PaymentStatus.CANCELLED,
            adapter.simulate(PaymentOutcome.CANCELLED));
    }

    @Test
    void rejectUnknownPayment() {
        UUID id = UUID.randomUUID();

        when(repository.findByIdAndCustomerId(id, "client-002"))
            .thenReturn(Optional.empty());

        var error = assertThrows(ResponseStatusException.class,
            () -> service.simulate(
                id, "client-002", PaymentOutcome.SUCCESS));

        assertEquals(404, error.getStatusCode().value());
    }
}
