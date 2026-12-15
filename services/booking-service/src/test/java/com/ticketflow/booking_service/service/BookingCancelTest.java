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
import org.mockito.InjectMocks;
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
class BookingCancelTest {

    @Mock BookingRepository bookings;
    @Mock OutboxRepository outbox;
    @Mock EventClient eventClient;
    @Mock CustomerClient customerClient;
    @Mock InventoryClient inventoryClient;
    @Mock InventoryReleaseRepository releaseRepository;

    InventoryReleaseService releaseService;
    BookingService bookingService;

    ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());

    @BeforeEach
    void setup() {
        releaseService = new InventoryReleaseService(releaseRepository, inventoryClient, objectMapper);
        bookingService = new BookingService(eventClient, customerClient, inventoryClient, bookings, outbox, objectMapper, releaseService);
        
        // Make stubbing lenient
        lenient().when(releaseRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        lenient().when(inventoryClient.release(anyLong(), any())).thenReturn(CompletableFuture.completedFuture(null));
    }

    private Booking createBooking(String reference, BookingStatus status) {
        Instant now = Instant.now();
        Booking booking = new Booking();
        booking.setReference(reference);
        booking.setCustomerId("customer-123");
        booking.setStatus(status);
        booking.setTotalAmount(new BigDecimal("100.00"));
        booking.setCurrency("MAD");
        booking.setExpiresAt(now.plusSeconds(900));
        booking.setCreatedAt(now.minusSeconds(100));
        booking.setUpdatedAt(now);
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
    void mine_returnsPagedBookings() {
        // Given
        Booking booking1 = createBooking("BK-1", BookingStatus.PENDING_PAYMENT);
        Booking booking2 = createBooking("BK-2", BookingStatus.CONFIRMED);
        Page<Booking> page = new PageImpl<>(List.of(booking1, booking2));
        
        when(bookings.findAllByCustomerId(eq("customer-123"), any(PageRequest.class)))
                .thenReturn(page);

        // When
        Page<BookingResponse> response = bookingService.mine("customer-123", PageRequest.of(0, 20));

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getContent()).hasSize(2);
        assertThat(response.getContent().get(0).reference()).isEqualTo("BK-1");
        assertThat(response.getContent().get(1).reference()).isEqualTo("BK-2");
    }

    @Test
    void getMine_returnsBookingWithLines() {
        // Given
        Booking booking = createBooking("BK-123", BookingStatus.PENDING_PAYMENT);
        when(bookings.findWithLinesByReferenceAndCustomerId("BK-123", "customer-123"))
                .thenReturn(Optional.of(booking));

        // When
        BookingResponse response = bookingService.getMine("BK-123", "customer-123");

        // Then
        assertThat(response).isNotNull();
        assertThat(response.reference()).isEqualTo("BK-123");
        assertThat(response.lines()).hasSize(1);
    }

    @Test
    void getMine_notFound_throwsNotFound() {
        // Given
        when(bookings.findWithLinesByReferenceAndCustomerId("BK-123", "customer-123"))
                .thenReturn(Optional.empty());

        // When/Then
        assertThatThrownBy(() -> bookingService.getMine("BK-123", "customer-123"))
                .isInstanceOf(BookingException.class)
                .hasMessageContaining("Booking not found");
    }

    @Test
    void cancel_pendingPayment_transitionsToCancelled() {
        // Given
        Booking booking = createBooking("BK-123", BookingStatus.PENDING_PAYMENT);
        when(bookings.findWithLinesByReferenceAndCustomerId("BK-123", "customer-123"))
                .thenReturn(Optional.of(booking));

        // When
        BookingResponse response = bookingService.cancel("BK-123", "customer-123");

        // Then
        assertThat(response).isNotNull();
        assertThat(response.status()).isEqualTo(BookingStatus.CANCELLED);
        verify(outbox).save(argThat(msg -> msg.getType().equals("BookingCancelled")));
        verify(inventoryClient).release(anyLong(), any());
    }

    @Test
    void cancel_alreadyCancelled_returnsCurrentBooking() {
        // Given
        Booking booking = createBooking("BK-123", BookingStatus.CANCELLED);
        when(bookings.findWithLinesByReferenceAndCustomerId("BK-123", "customer-123"))
                .thenReturn(Optional.of(booking));

        // When
        BookingResponse response = bookingService.cancel("BK-123", "customer-123");

        // Then
        assertThat(response).isNotNull();
        assertThat(response.status()).isEqualTo(BookingStatus.CANCELLED);
        verify(outbox, never()).save(any());
        verify(inventoryClient, never()).release(anyLong(), any());
    }

    @Test
    void cancel_confirmed_throwsConflict() {
        // Given
        Booking booking = createBooking("BK-123", BookingStatus.CONFIRMED);
        when(bookings.findWithLinesByReferenceAndCustomerId("BK-123", "customer-123"))
                .thenReturn(Optional.of(booking));

        // When/Then
        assertThatThrownBy(() -> bookingService.cancel("BK-123", "customer-123"))
                .isInstanceOf(BookingException.class)
                .hasMessageContaining("cannot be cancelled in its current state");
    }

    @Test
    void cancel_expired_throwsConflict() {
        // Given
        Booking booking = createBooking("BK-123", BookingStatus.EXPIRED);
        when(bookings.findWithLinesByReferenceAndCustomerId("BK-123", "customer-123"))
                .thenReturn(Optional.of(booking));

        // When/Then
        assertThatThrownBy(() -> bookingService.cancel("BK-123", "customer-123"))
                .isInstanceOf(BookingException.class)
                .hasMessageContaining("cannot be cancelled in its current state");
    }

    @Test
    void cancel_refunded_throwsConflict() {
        // Given
        Booking booking = createBooking("BK-123", BookingStatus.REFUNDED);
        when(bookings.findWithLinesByReferenceAndCustomerId("BK-123", "customer-123"))
                .thenReturn(Optional.of(booking));

        // When/Then
        assertThatThrownBy(() -> bookingService.cancel("BK-123", "customer-123"))
                .isInstanceOf(BookingException.class)
                .hasMessageContaining("cannot be cancelled in its current state");
    }

    @Test
    void cancel_notFound_throwsNotFound() {
        // Given
        when(bookings.findWithLinesByReferenceAndCustomerId("BK-123", "customer-123"))
                .thenReturn(Optional.empty());

        // When/Then
        assertThatThrownBy(() -> bookingService.cancel("BK-123", "customer-123"))
                .isInstanceOf(BookingException.class)
                .hasMessageContaining("Booking not found");
    }

    @Test
    void internal_returnsBookingWithLines() {
        // Given
        Booking booking = createBooking("BK-123", BookingStatus.PENDING_PAYMENT);
        when(bookings.findWithLinesByReferenceAndCustomerId("BK-123", "customer-123"))
                .thenReturn(Optional.of(booking));

        // When
        BookingResponse response = bookingService.internal("BK-123", "customer-123");

        // Then
        assertThat(response).isNotNull();
        assertThat(response.reference()).isEqualTo("BK-123");
        assertThat(response.lines()).hasSize(1);
    }
}
