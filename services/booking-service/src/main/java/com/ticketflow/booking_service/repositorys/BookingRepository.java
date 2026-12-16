package com.ticketflow.booking_service.repositorys;

import com.ticketflow.booking_service.entities.*;
import java.time.Instant;
import java.util.*;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface BookingRepository extends JpaRepository<Booking, Long> {
    Optional<Booking> findByIdempotencyKey(String key);
    Optional<Booking> findByReferenceAndCustomerId(String reference, String customerId);
    Optional<Booking> findByReference(String reference);
    Page<Booking> findAllByCustomerId(String customerId, Pageable pageable);
    @EntityGraph(attributePaths="lines") Optional<Booking> findWithLinesByReferenceAndCustomerId(String reference, String customerId);
    @EntityGraph(attributePaths="lines") Optional<Booking> findWithLinesByReference(String reference);
    @Query("select b from Booking b where b.status = :status and b.expiresAt <= :now order by b.expiresAt")
    List<Booking> findExpired(@Param("status") BookingStatus status, @Param("now") Instant now, Pageable pageable);
    @Modifying @Query("update Booking b set b.status = :next where b.id = :id and b.status = :expected and b.expiresAt <= :now")
    int transitionExpired(@Param("id") Long id, @Param("expected") BookingStatus expected, @Param("next") BookingStatus next, @Param("now") Instant now);
}
