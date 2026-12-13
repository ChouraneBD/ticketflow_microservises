package com.ticketflow.event_service.entities;

import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;
import org.hibernate.annotations.Check;

import java.math.BigDecimal;

@Entity
@Table(name = "ticket_tiers")
@Check(constraints = "available_capacity >= 0 AND total_capacity >= 0")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TicketTier {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "event_id", nullable = false)
    private Event event;

    @NotBlank
    @Column(nullable = false)
    private String name;

    @NotNull
    @DecimalMin("0.00")
    @Column(name = "unit_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal unitPrice;

    @NotBlank
    @Column(nullable = false, length = 3)
    @Builder.Default
    private String currency = "MAD";

    @NotNull
    @Min(1)
    @Column(name = "total_capacity", nullable = false)
    private Integer totalCapacity;

    @NotNull
    @Min(0)
    @Column(name = "available_capacity", nullable = false)
    private Integer availableCapacity;

    @NotNull
    @Min(1)
    @Column(name = "max_per_order", nullable = false)
    @Builder.Default
    private Integer maxPerOrder = 10;

    @Version
    private Long version;
}