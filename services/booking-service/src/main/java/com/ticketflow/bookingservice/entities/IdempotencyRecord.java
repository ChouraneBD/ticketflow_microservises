package com.ticketflow.bookingservice.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "ticketflow_booking_idempotency", uniqueConstraints = @UniqueConstraint(
        name = "uk_ticketflow_booking_idempotency_customer_key",
        columnNames = {"customer_id", "idempotency_key"}), indexes = {
        @Index(name = "idx_ticketflow_booking_idempotency_customer", columnList = "customer_id")
})
public class IdempotencyRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "customer_id", nullable = false)
    private Long customerId;

    @Column(name = "idempotency_key", nullable = false, length = 100)
    private String idempotencyKey;

    @Column(name = "request_hash", nullable = false, length = 64)
    private String requestHash;

    @Column(name = "booking_id", nullable = false)
    private Long bookingId;

    protected IdempotencyRecord() {
    }

    public IdempotencyRecord(Long customerId, String idempotencyKey, String requestHash, Long bookingId) {
        this.customerId = customerId;
        this.idempotencyKey = idempotencyKey;
        this.requestHash = requestHash;
        this.bookingId = bookingId;
    }

    public String getRequestHash() { return requestHash; }
    public Long getBookingId() { return bookingId; }
}
