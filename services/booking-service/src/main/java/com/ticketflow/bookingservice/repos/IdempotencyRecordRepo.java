package com.ticketflow.bookingservice.repos;

import com.ticketflow.bookingservice.entities.IdempotencyRecord;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IdempotencyRecordRepo extends JpaRepository<IdempotencyRecord, Long> {
    Optional<IdempotencyRecord> findByCustomerIdAndIdempotencyKey(Long customerId, String idempotencyKey);
}
