package com.ticketflow.booking_service.entities;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

@Entity
@Table(name = "booking_inventory_releases")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InventoryReleaseTask {

    @Id
    private String operationId;

    @Column(name = "booking_reference", nullable = false)
    private String bookingReference;

    @Column(nullable = false, length = 4000)
    private String allocations;

    @Column(name = "created_at", nullable = false)
    @Builder.Default
    private Instant createdAt = Instant.now();

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(nullable = false)
    @Builder.Default
    private int attempts = 0;

    public InventoryReleaseTask(String operationId, String bookingReference, String allocations) {
        this.operationId = operationId;
        this.bookingReference = bookingReference;
        this.allocations = allocations;
    }

    public void complete() {
        this.completedAt = Instant.now();
    }

    public void failed() {
        this.attempts++;
    }
}
