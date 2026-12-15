package com.ticketflow.booking_service.service;

import com.ticketflow.booking_service.client.CustomerClient;
import com.ticketflow.booking_service.client.EventClient;
import com.ticketflow.booking_service.client.InventoryClient;
import com.ticketflow.booking_service.dto.BookingCreateRequest;
import com.ticketflow.booking_service.dto.BookingResponse;
import com.ticketflow.booking_service.dto.EventResponse;
import com.ticketflow.booking_service.entities.Booking;
import com.ticketflow.booking_service.entities.BookingStatus;
import com.ticketflow.booking_service.exception.BookingException;
import com.ticketflow.booking_service.repositorys.BookingRepository;
import com.ticketflow.booking_service.repositorys.OutboxRepository;
import com.ticketflow.booking_service.service.InventoryReleaseService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookingServiceCreateTest {

    @Mock BookingRepository bookings;
    @Mock OutboxRepository outbox;
    @Mock EventClient eventClient;
    @Mock CustomerClient customerClient;
    @Mock InventoryClient inventoryClient;
    @Mock InventoryReleaseService releaseService;

    @InjectMocks
    BookingService service;

    @BeforeEach
    void setup() {
        service = new BookingService(eventClient, customerClient, inventoryClient, bookings, outbox, new ObjectMapper(), releaseService);
    }

    @Test
    void create_missingIdempotencyKey_throwsBadRequest() {
        // Given
        BookingCreateRequest request = new BookingCreateRequest(
                List.of(new BookingCreateRequest.BookingLineRequest(1L, 10L, 2))
        );

        // When/Then
        assertThatThrownBy(() -> service.create(request, "customer-123", null))
                .isInstanceOf(BookingException.class)
                .hasMessageContaining("Idempotency-Key header is required");

        assertThatThrownBy(() -> service.create(request, "customer-123", ""))
                .isInstanceOf(BookingException.class)
                .hasMessageContaining("Idempotency-Key header is required");
    }

    @Test
    void create_idempotencyKeyTooLong_throwsBadRequest() {
        // Given
        String longKey = "a".repeat(201);
        BookingCreateRequest request = new BookingCreateRequest(
                List.of(new BookingCreateRequest.BookingLineRequest(1L, 10L, 2))
        );

        // When/Then
        assertThatThrownBy(() -> service.create(request, "customer-123", longKey))
                .isInstanceOf(BookingException.class)
                .hasMessageContaining("at most 200 characters");
    }

    @Test
    void create_customerNotEligible_throwsForbidden() {
        // Given
        String customerId = "customer-123";
        String idempotencyKey = "idem-key-1";
        BookingCreateRequest request = new BookingCreateRequest(
                List.of(new BookingCreateRequest.BookingLineRequest(1L, 10L, 2))
        );

        when(bookings.findByIdempotencyKey(idempotencyKey)).thenReturn(Optional.empty());
        when(customerClient.checkEligibility(customerId))
                .thenReturn(CompletableFuture.failedFuture(
                        new BookingException(HttpStatus.FORBIDDEN, "Customer not eligible")));

        // When/Then
        assertThatThrownBy(() -> service.create(request, customerId, idempotencyKey))
                .isInstanceOf(BookingException.class)
                .hasMessageContaining("Customer not eligible");
    }

    @Test
    void create_eventClientUnavailable_throwsServiceUnavailable() {
        // Given
        String customerId = "customer-123";
        String idempotencyKey = "idem-key-1";
        BookingCreateRequest request = new BookingCreateRequest(
                List.of(new BookingCreateRequest.BookingLineRequest(1L, 10L, 2))
        );

        when(bookings.findByIdempotencyKey(idempotencyKey)).thenReturn(Optional.empty());
        when(customerClient.checkEligibility(customerId)).thenReturn(CompletableFuture.completedFuture(null));
        when(eventClient.getById(1L))
                .thenReturn(CompletableFuture.failedFuture(
                        new RuntimeException("Connection refused")));

        // When/Then
        assertThatThrownBy(() -> service.create(request, customerId, idempotencyKey))
                .isInstanceOf(BookingException.class)
                .hasMessageContaining("Event pricing service is unavailable");
    }

    @Test
    void create_tierNotFound_throwsConflict() {
        // Given
        String customerId = "customer-123";
        String idempotencyKey = "idem-key-1";
        BookingCreateRequest request = new BookingCreateRequest(
                List.of(new BookingCreateRequest.BookingLineRequest(1L, 999L, 2))
        );

        EventResponse event = new EventResponse();
        event.setId(1L);
        event.setTicketTiers(List.of());

        when(bookings.findByIdempotencyKey(idempotencyKey)).thenReturn(Optional.empty());
        when(customerClient.checkEligibility(customerId)).thenReturn(CompletableFuture.completedFuture(null));
        when(eventClient.getById(1L)).thenReturn(CompletableFuture.completedFuture(event));

        // When/Then
        assertThatThrownBy(() -> service.create(request, customerId, idempotencyKey))
                .isInstanceOf(BookingException.class)
                .hasMessageContaining("Ticket tier or authoritative price was not found");
    }

    @Test
    void create_multiCurrency_throwsBadRequest() {
        // Given
        String customerId = "customer-123";
        String idempotencyKey = "idem-key-1";
        BookingCreateRequest request = new BookingCreateRequest(
                List.of(
                        new BookingCreateRequest.BookingLineRequest(1L, 10L, 2),
                        new BookingCreateRequest.BookingLineRequest(2L, 20L, 1)
                )
        );

        EventResponse event1 = new EventResponse();
        event1.setId(1L);
        EventResponse.TicketTier tier1 = new EventResponse.TicketTier();
        tier1.setId(10L);
        tier1.setUnitPrice(new BigDecimal("100.00"));
        tier1.setCurrency("MAD");
        event1.setTicketTiers(List.of(tier1));

        EventResponse event2 = new EventResponse();
        event2.setId(2L);
        EventResponse.TicketTier tier2 = new EventResponse.TicketTier();
        tier2.setId(20L);
        tier2.setUnitPrice(new BigDecimal("50.00"));
        tier2.setCurrency("EUR");
        event2.setTicketTiers(List.of(tier2));

        when(bookings.findByIdempotencyKey(idempotencyKey)).thenReturn(Optional.empty());
        when(customerClient.checkEligibility(customerId)).thenReturn(CompletableFuture.completedFuture(null));
        when(eventClient.getById(1L)).thenReturn(CompletableFuture.completedFuture(event1));
        when(eventClient.getById(2L)).thenReturn(CompletableFuture.completedFuture(event2));

        // When/Then
        assertThatThrownBy(() -> service.create(request, customerId, idempotencyKey))
                .isInstanceOf(BookingException.class)
                .hasMessageContaining("multiple currencies");
    }

    @Test
    void create_inventoryReserveFails_throwsConflict() {
        // Given
        String customerId = "customer-123";
        String idempotencyKey = "idem-key-1";
        BookingCreateRequest request = new BookingCreateRequest(
                List.of(new BookingCreateRequest.BookingLineRequest(1L, 10L, 2))
        );

        EventResponse event = new EventResponse();
        event.setId(1L);
        EventResponse.TicketTier tier = new EventResponse.TicketTier();
        tier.setId(10L);
        tier.setUnitPrice(new BigDecimal("100.00"));
        tier.setCurrency("MAD");
        event.setTicketTiers(List.of(tier));

        when(bookings.findByIdempotencyKey(idempotencyKey)).thenReturn(Optional.empty());
        when(customerClient.checkEligibility(customerId)).thenReturn(CompletableFuture.completedFuture(null));
        when(eventClient.getById(1L)).thenReturn(CompletableFuture.completedFuture(event));
        
        InventoryClient.ReserveResponse reserveResponse = new InventoryClient.ReserveResponse(false, null);
        when(inventoryClient.reserve(anyLong(), any())).thenReturn(CompletableFuture.completedFuture(reserveResponse));

        // When/Then
        assertThatThrownBy(() -> service.create(request, customerId, idempotencyKey))
                .isInstanceOf(BookingException.class)
                .hasMessageContaining("Insufficient inventory");
    }

    @Test
    void create_duplicateIdempotencyKeyDifferentHash_throwsConflict() {
        // Given
        String customerId = "customer-123";
        String idempotencyKey = "idem-key-1";
        BookingCreateRequest request = new BookingCreateRequest(
                List.of(new BookingCreateRequest.BookingLineRequest(1L, 10L, 2))
        );

        Booking existingBooking = new Booking();
        existingBooking.setReference("BK-EXISTING123");
        existingBooking.setIdempotencyKey(idempotencyKey);
        existingBooking.setRequestHash("different-hash");

        when(bookings.findByIdempotencyKey(idempotencyKey)).thenReturn(Optional.of(existingBooking));

        // When/Then
        assertThatThrownBy(() -> service.create(request, customerId, idempotencyKey))
                .isInstanceOf(BookingException.class)
                .hasMessageContaining("Idempotency key was already used with a different request");
    }
}
