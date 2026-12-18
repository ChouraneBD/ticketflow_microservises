package com.ticketflow.ticketservice.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
import com.ticketflow.ticketservice.enums.TicketStatus;

@Entity
@Table(name = "tickets",
    uniqueConstraints = @UniqueConstraint(
        columnNames = {
            "booking_reference",
            "ticket_tier_id",
            "unit_number"
        }
    ))
public class Ticket {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    public UUID id;

    @Column(name = "booking_reference", nullable = false)
    public String bookingReference;

    @Column(nullable = false)
    public String customerId;

    @Column(nullable = false)
    public String eventId;

    @Column(name = "ticket_tier_id", nullable = false)
    public String ticketTierId;

    @Column(name = "unit_number", nullable = false)
    public int unitNumber;

    @Column(nullable = false, unique = true)
    public String ticketCode;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    public TicketStatus status = TicketStatus.VALID;

    @Column(nullable = false)
    public Instant issuedAt = Instant.now();

    @Column(nullable = false)
    public String correlationId;

    @Column(nullable = false)
    public boolean issuedPublished = false;

    @Version
    public Long version;
}
