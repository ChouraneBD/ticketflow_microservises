package com.ticketflow.eventservice.entities;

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
import java.time.Instant;

@Entity
@Table(name = "ticket_tiers", indexes = {
        @Index(name = "idx_ticket_tiers_event", columnList = "event_id"),
        @Index(name = "idx_ticket_tiers_price", columnList = "price")
})
@Check(constraints = "price >= 0 AND quantity > 0 AND sales_start_date < sales_end_date")
public class TicketTier {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "event_id", nullable = false)
    private Event event;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(length = 1000)
    private String description;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    @Column(nullable = false)
    private int quantity;

    @Column(nullable = false)
    private Instant salesStartDate;

    @Column(nullable = false)
    private Instant salesEndDate;

    protected TicketTier() {
    }

    public TicketTier(String name, String description, BigDecimal price, int quantity,
                      Instant salesStartDate, Instant salesEndDate) {
        this.name = name;
        this.description = description;
        this.price = price;
        this.quantity = quantity;
        this.salesStartDate = salesStartDate;
        this.salesEndDate = salesEndDate;
    }

    public void assignTo(Event event) {
        this.event = event;
    }

    public void update(String name, String description, BigDecimal price, int quantity,
                       Instant salesStartDate, Instant salesEndDate) {
        this.name = name;
        this.description = description;
        this.price = price;
        this.quantity = quantity;
        this.salesStartDate = salesStartDate;
        this.salesEndDate = salesEndDate;
    }

    public Long getId() { return id; }
    public Event getEvent() { return event; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public BigDecimal getPrice() { return price; }
    public int getQuantity() { return quantity; }
    public Instant getSalesStartDate() { return salesStartDate; }
    public Instant getSalesEndDate() { return salesEndDate; }
}
