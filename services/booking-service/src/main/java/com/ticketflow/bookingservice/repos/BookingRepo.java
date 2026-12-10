package com.ticketflow.bookingservice.repos;

import com.ticketflow.bookingservice.entities.Booking;
import com.ticketflow.bookingservice.entities.BookingStatus;
import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Collection;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BookingRepo extends JpaRepository<Booking, Long> {

    @EntityGraph(attributePaths = "lines")
    Optional<Booking> findWithLinesById(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @EntityGraph(attributePaths = "lines")
    @Query("select booking from Booking booking where booking.id = :id")
    Optional<Booking> findLockedWithLinesById(@Param("id") Long id);

    @EntityGraph(attributePaths = "lines")
    Optional<Booking> findByBookingReference(String bookingReference);

    @Query("select booking.id from Booking booking where booking.customerId = :customerId "
            + "order by booking.createdAt desc, booking.id desc")
    Page<Long> findIdsForCustomer(@Param("customerId") Long customerId, Pageable pageable);

    @EntityGraph(attributePaths = "lines")
    List<Booking> findWithLinesByIdIn(Collection<Long> ids);

    long countByCustomerIdAndStatus(Long customerId, BookingStatus status);

    @Query("select count(distinct line.eventId) from BookingLine line "
            + "where line.booking.customerId = :customerId and line.booking.status = :status")
    long countDistinctEvents(Long customerId, BookingStatus status);

    @Query("select booking.currency as currency, sum(booking.totalAmount) as total "
            + "from Booking booking where booking.customerId = :customerId and booking.status = :status "
            + "group by booking.currency")
    List<CurrencyTotal> sumTotalsByCurrency(Long customerId, BookingStatus status);

    interface CurrencyTotal {
        String getCurrency();
        BigDecimal getTotal();
    }

    @Query("select booking.id from Booking booking where booking.status = :status "
            + "and booking.expiresAt <= :now order by booking.expiresAt")
    List<Long> findExpiredIds(@Param("status") BookingStatus status, @Param("now") Instant now,
                              Pageable pageable);
}
