package com.ticketflow.bookingservice.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "ticketflow_booking_outbox", uniqueConstraints = @UniqueConstraint(
        name = "uk_ticketflow_booking_outbox_booking_type",
        columnNames = {"booking_id", "event_type"}),
        indexes = @Index(name = "idx_ticketflow_booking_outbox_booking", columnList = "booking_id"))
public class BookingOutboxMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "booking_id", nullable = false)
    private Booking booking;

    @Column(name = "event_type", nullable = false, length = 32)
    private String eventType;

    protected BookingOutboxMessage() {
    }
}
