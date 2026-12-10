package com.ticketflow.bookingservice.service;

import com.ticketflow.bookingservice.entities.BookingStatus;
import com.ticketflow.bookingservice.repos.BookingRepo;
import java.time.Clock;
import java.time.Instant;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
public class BookingExpirationService {

    private final BookingRepo bookingRepo;
    private final BookingLifecycleService lifecycleService;
    private final Clock clock;

    public BookingExpirationService(
            BookingRepo bookingRepo, BookingLifecycleService lifecycleService, Clock clock) {
        this.bookingRepo = bookingRepo;
        this.lifecycleService = lifecycleService;
        this.clock = clock;
    }

    @Scheduled(fixedDelayString = "${ticketflow.booking.expiration-scan-interval:PT30S}")
    public void expireDueBookings() {
        Instant now = Instant.now(clock);
        bookingRepo.findExpiredIds(BookingStatus.PENDING_PAYMENT, now, PageRequest.of(0, 100))
                .forEach(lifecycleService::expire);
    }

    public boolean expire(Long bookingId) {
        return lifecycleService.expire(bookingId);
    }
}
