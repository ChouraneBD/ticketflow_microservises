package com.ticketflow.bookingservice.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;
import org.hibernate.annotations.ColumnDefault;
import org.hibernate.annotations.Check;

@Entity
@Table(name = "ticketflow_booking_inventory", uniqueConstraints = @UniqueConstraint(
        name = "uk_ticketflow_booking_inventory_event_tier",
        columnNames = {"event_id", "ticket_tier_id"}), indexes = {
        @Index(name = "idx_ticketflow_booking_inventory_event", columnList = "event_id"),
        @Index(name = "idx_ticketflow_booking_inventory_tier", columnList = "ticket_tier_id"),
        @Index(name = "idx_ticketflow_booking_inventory_version", columnList = "version")
})
@Check(constraints = "total_quantity >= 0 AND reserved_quantity >= 0 AND sold_quantity >= 0 AND reserved_quantity + sold_quantity <= total_quantity")
public class Inventory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "event_id", nullable = false)
    private Long eventId;

    @Column(name = "ticket_tier_id", nullable = false)
    private Long ticketTierId;

    @Column(nullable = false)
    private int totalQuantity;

    @Column(nullable = false)
    @ColumnDefault("0")
    private int reservedQuantity;

    @Column(nullable = false)
    @ColumnDefault("0")
    private int soldQuantity;

    @Version
    @ColumnDefault("0")
    private Long version;

    protected Inventory() {
    }

    public Inventory(Long eventId, Long ticketTierId, int totalQuantity) {
        this.eventId = eventId;
        this.ticketTierId = ticketTierId;
        this.totalQuantity = totalQuantity;
    }

    public Long getId() { return id; }
    public Long getEventId() { return eventId; }
    public Long getTicketTierId() { return ticketTierId; }
    public int getTotalQuantity() { return totalQuantity; }
    public int getReservedQuantity() { return reservedQuantity; }
    public int getSoldQuantity() { return soldQuantity; }
    public int getAvailableQuantity() { return totalQuantity - reservedQuantity - soldQuantity; }
}
