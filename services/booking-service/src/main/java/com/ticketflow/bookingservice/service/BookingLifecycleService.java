package com.ticketflow.bookingservice.service;

import com.ticketflow.bookingservice.entities.Booking;
import com.ticketflow.bookingservice.entities.BookingLine;
import com.ticketflow.bookingservice.entities.BookingStatus;
import com.ticketflow.bookingservice.exceptions.ResourceNotFoundException;
import com.ticketflow.bookingservice.exceptions.BookingRuleException;
import com.ticketflow.bookingservice.repos.BookingRepo;
import com.ticketflow.bookingservice.repos.InventoryRepo;
import java.time.Clock;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BookingLifecycleService {

    private final BookingRepo bookingRepo;
    private final InventoryRepo inventoryRepo;
    private final Clock clock;
    private final BookingOutbox outbox;

    public BookingLifecycleService(BookingRepo bookingRepo, InventoryRepo inventoryRepo, Clock clock,
                                   BookingOutbox outbox) {
        this.bookingRepo = bookingRepo;
        this.inventoryRepo = inventoryRepo;
        this.clock = clock;
        this.outbox = outbox;
    }

    @Transactional
    public Booking cancel(Long bookingId, Long owner) {
        Booking booking = bookingRepo.findLockedWithLinesById(bookingId)
                .filter(record -> record.getCustomerId().equals(owner))
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));
        if (booking.getStatus() == BookingStatus.CANCELLED) return booking;
        Instant now = Instant.now(clock);
        if (booking.getStatus() != BookingStatus.PENDING_PAYMENT || !now.isBefore(booking.getExpiresAt())) {
            throw new BookingRuleException("Only an active unpaid reservation can be cancelled");
        }
        booking.cancel(now);
        releaseInventory(booking);
        outbox.record(bookingId, "BookingCancelled");
        return booking;
    }

    @Transactional
    public boolean expire(Long bookingId) {
        Booking booking = bookingRepo.findLockedWithLinesById(bookingId).orElse(null);
        if (booking == null || booking.getStatus() != BookingStatus.PENDING_PAYMENT
                || booking.getExpiresAt().isAfter(Instant.now(clock))) {
            return false;
        }
        booking.expire(Instant.now(clock));
        releaseInventory(booking);
        outbox.record(bookingId, "BookingExpired");
        return true;
    }

    private void releaseInventory(Booking booking) {
        for (BookingLine line : booking.getLines()) {
            requireInventoryUpdate(inventoryRepo.release(
                    line.getEventId(), line.getTicketTierId(), line.getQuantity()));
        }
    }

    private void requireInventoryUpdate(int updatedRows) {
        if (updatedRows != 1) {
            throw new IllegalStateException("Inventory state is inconsistent with the booking");
        }
    }
}
