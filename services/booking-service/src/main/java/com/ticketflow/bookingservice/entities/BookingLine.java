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
import org.hibernate.annotations.Check;
import java.math.BigDecimal;

@Entity
@Table(name = "ticketflow_booking_lines", indexes = {
        @Index(name = "idx_ticketflow_booking_lines_booking", columnList = "booking_id"),
        @Index(name = "idx_ticketflow_booking_lines_event", columnList = "event_id"),
        @Index(name = "idx_ticketflow_booking_lines_tier", columnList = "ticket_tier_id")
})
@Check(constraints = "quantity > 0 AND unit_price >= 0")
public class BookingLine {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "booking_id", nullable = false)
    private Booking booking;

    @Column(nullable = false)
    private Long eventId;

    @Column(nullable = false)
    private Long ticketTierId;

    @Column(nullable = false)
    private String eventTitle;

    @Column(nullable = false)
    private String ticketTierName;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal unitPrice;

    @Column(nullable = false)
    private int quantity;

    protected BookingLine() {
    }

    public BookingLine(Booking booking, Long eventId, Long ticketTierId, String eventTitle,
                       String ticketTierName, BigDecimal unitPrice, int quantity) {
        this.booking = booking;
        this.eventId = eventId;
        this.ticketTierId = ticketTierId;
        this.eventTitle = eventTitle;
        this.ticketTierName = ticketTierName;
        this.unitPrice = unitPrice;
        this.quantity = quantity;
    }

    public Long getId() { return id; }
    public Booking getBooking() { return booking; }
    public Long getEventId() { return eventId; }
    public Long getTicketTierId() { return ticketTierId; }
    public String getEventTitle() { return eventTitle; }
    public String getTicketTierName() { return ticketTierName; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public int getQuantity() { return quantity; }
    public BigDecimal getSubtotal() { return unitPrice.multiply(BigDecimal.valueOf(quantity)); }
}
