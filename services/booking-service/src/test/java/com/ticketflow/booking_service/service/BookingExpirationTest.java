package com.ticketflow.booking_service.service;

import com.ticketflow.booking_service.client.CustomerClient;
import com.ticketflow.booking_service.client.EventClient;
import com.ticketflow.booking_service.client.InventoryClient;
import com.ticketflow.booking_service.dto.BookingCreateRequest;
import com.ticketflow.booking_service.dto.BookingResponse;
import com.ticketflow.booking_service.dto.EventResponse;
import com.ticketflow.booking_service.entities.Booking;
import com.ticketflow.booking_service.entities.BookingLine;
import com.ticketflow.booking_service.entities.BookingStatus;
import com.ticketflow.booking_service.entities.InventoryReleaseTask;
import com.ticketflow.booking_service.exception.BookingException;
import com.ticketflow.booking_service.repositorys.BookingRepository;
import com.ticketflow.booking_service.repositorys.InventoryReleaseRepository;
import com.ticketflow.booking_service.repositorys.OutboxRepository;
import com.ticketflow.booking_service.service.InventoryReleaseService;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.quality.Strictness;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookingExpirationTest {

    @Mock BookingRepository bookings;
    @Mock OutboxRepository outbox;
    @Mock EventClient eventClient;
    @Mock CustomerClient customerClient;
    @Mock InventoryClient inventoryClient;
    @Mock InventoryReleaseRepository releaseRepository;

    InventoryReleaseService releaseService;
    BookingService bookingService;
    BookingExpirationScheduler scheduler;

    // Create ObjectMapper with JavaTimeModule for Instant serialization
    ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());

    @BeforeEach
    void setup() {
        releaseService = new InventoryReleaseService(releaseRepository, inventoryClient, objectMapper);
        bookingService = new BookingService(eventClient, customerClient, inventoryClient, bookings, outbox, objectMapper, releaseService);
        scheduler = new BookingExpirationScheduler(bookingService, releaseService);
        
        // Make stubbing lenient to avoid conflicts between tests
        lenient().when(bookings.findExpired(any(), any(), any())).thenReturn(List.of());
        lenient().when(bookings.transitionExpired(anyLong(), any(), any(), any())).thenReturn(0);
        lenient().when(bookings.findWithLinesByReference(anyString())).thenReturn(Optional.empty());
        lenient().when(releaseRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    private Booking createExpiredBooking(String reference) {
        Instant now = Instant.now();
        Booking booking = new Booking();
        booking.setReference(reference);
        booking.setCustomerId("customer-123");
        booking.setStatus(BookingStatus.PENDING_PAYMENT);
        booking.setTotalAmount(new BigDecimal("100.00"));
        booking.setCurrency("MAD");
        booking.setExpiresAt(now.minusSeconds(100));
        booking.setCreatedAt(now.minusSeconds(200));
        booking.setUpdatedAt(now.minusSeconds(100));
        booking.setIdempotencyKey("idem-" + reference);
        booking.setRequestHash("hash-" + reference);
        booking.setVersion(0L);
        
        // Add a booking line
        BookingLine line = new BookingLine(1L, 10L, 2, new BigDecimal("50.00"));
        line.setBooking(booking);
        booking.setLines(new ArrayList<>(List.of(line)));
        
        return booking;
    }

    @Test
    void expireDue_expiredBooking_transitionsToExpiredAndPublishesEvent() {
        // Given
        Booking expiredBooking = createExpiredBooking("BK-EXPIRED123");

        when(bookings.findExpired(eq(BookingStatus.PENDING_PAYMENT), any(Instant.class), any(PageRequest.class)))
                .thenReturn(List.of(expiredBooking));
        when(bookings.transitionExpired(eq(expiredBooking.getId()), eq(BookingStatus.PENDING_PAYMENT), eq(BookingStatus.EXPIRED), any(Instant.class)))
                .thenReturn(1);
        when(bookings.findWithLinesByReference("BK-EXPIRED123")).thenReturn(Optional.of(expiredBooking));

        // When
        bookingService.expireDue();

        // Then
        verify(bookings).transitionExpired(eq(expiredBooking.getId()), eq(BookingStatus.PENDING_PAYMENT), eq(BookingStatus.EXPIRED), any(Instant.class));
        verify(outbox).save(argThat(msg -> msg.getType().equals("BookingExpired")));
        verify(releaseRepository).save(argThat(task -> task.getOperationId().equals("expire-BK-EXPIRED123")));
    }

    @Test
    void expireDue_alreadyProcessedBooking_skips() {
        // Given
        Booking expiredBooking = createExpiredBooking("BK-EXPIRED123");

        when(bookings.findExpired(eq(BookingStatus.PENDING_PAYMENT), any(Instant.class), any(PageRequest.class)))
                .thenReturn(List.of(expiredBooking));
        when(bookings.transitionExpired(eq(expiredBooking.getId()), eq(BookingStatus.PENDING_PAYMENT), eq(BookingStatus.EXPIRED), any(Instant.class)))
                .thenReturn(0); // No rows changed - already processed

        // When
        bookingService.expireDue();

        // Then
        verify(bookings).transitionExpired(eq(expiredBooking.getId()), eq(BookingStatus.PENDING_PAYMENT), eq(BookingStatus.EXPIRED), any(Instant.class));
        verify(outbox, never()).save(any());
        verify(releaseRepository, never()).save(any());
    }

    @Test
    void expireDue_nonPendingBooking_skips() {
        // The query only returns PENDING_PAYMENT bookings, so empty list means no bookings to process
        when(bookings.findExpired(eq(BookingStatus.PENDING_PAYMENT), any(Instant.class), any(PageRequest.class)))
                .thenReturn(List.of());

        // When
        bookingService.expireDue();

        // Then
        verify(bookings).findExpired(eq(BookingStatus.PENDING_PAYMENT), any(Instant.class), any(PageRequest.class));
        verify(bookings, never()).transitionExpired(anyLong(), any(), any(), any());
        verify(outbox, never()).save(any());
        verify(releaseRepository, never()).save(any());
    }
}
