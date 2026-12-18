package com.ticketflow.paymentservice.repository;

import com.ticketflow.paymentservice.entity.PaymentAttempt;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;
import java.util.Optional;

public interface PaymentRepository
        extends JpaRepository<PaymentAttempt, UUID> {

    Optional<PaymentAttempt> findByCustomerIdAndIdempotencyKey(
        String customerId, String idempotencyKey
    );

    Optional<PaymentAttempt> findByIdAndCustomerId(
        UUID id, String customerId
    );

    java.util.List<PaymentAttempt>
        findTop20ByStatusNotAndResultPublishedFalseOrderByCreatedAtAsc(
            com.ticketflow.paymentservice.enums.PaymentStatus status
        );
}
