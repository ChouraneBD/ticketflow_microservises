package com.ticketflow.paymentservice.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import com.ticketflow.paymentservice.enums.PaymentStatus;

@Entity
@Table(name = "payment_attempts",
    uniqueConstraints = @UniqueConstraint(
        columnNames = {"customer_id", "idempotency_key"}
    ))
public class PaymentAttempt {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    public UUID id;

    @Column(nullable = false)
    public String bookingReference;

    @Column(name = "customer_id", nullable = false)
    public String customerId;

    @Column(nullable = false, precision = 19, scale = 2)
    public BigDecimal amount;

    @Column(nullable = false, length = 3)
    public String currency;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    public PaymentStatus status = PaymentStatus.PENDING;

    @Column(name = "idempotency_key", nullable = false)
    public String idempotencyKey;

    @Column(nullable = false)
    public Instant createdAt = Instant.now();

    @Version
    public Long version;

    @Column(nullable = false)
    public boolean resultPublished = false;
}
