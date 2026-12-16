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
import com.ticketflow.booking_service.entities.ProcessedMessage;
import com.ticketflow.booking_service.exception.BookingException;
import com.ticketflow.booking_service.repositorys.BookingRepository;
import com.ticketflow.booking_service.repositorys.OutboxRepository;
import com.ticketflow.booking_service.repositorys.ProcessedMessageRepository;
import com.ticketflow.booking_service.service.InventoryReleaseService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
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
class PaymentEventConsumerTest {

    @Mock BookingRepository bookings;
    @Mock OutboxRepository outbox;
    @Mock EventClient eventClient;
    @Mock CustomerClient customerClient;
    @Mock InventoryClient inventoryClient;
    @Mock ProcessedMessageRepository inbox;

    InventoryReleaseService releaseService;
    BookingService bookingService;
    PaymentEventConsumer consumer;

    ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());

    @BeforeEach
    void setup() {
        releaseService = new InventoryReleaseService(mock(com.ticketflow.booking_service.repositorys.InventoryReleaseRepository.class), inventoryClient, objectMapper);
        bookingService = new BookingService(eventClient, customerClient, inventoryClient, bookings, outbox, objectMapper, releaseService);
        consumer = new PaymentEventConsumer(inbox, bookingService);
        
        // Make stubbing lenient
        lenient().when(inbox.existsById(anyString())).thenReturn(false);
        lenient().when(inbox.saveAndFlush(any())).thenAnswer(inv -> inv.getArgument(0));
        lenient().when(outbox.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    private Booking createPendingBooking(String reference) {
        Instant now = Instant.now();
        Booking booking = new Booking();
        booking.setReference(reference);
        booking.setCustomerId("customer-123");
        booking.setStatus(BookingStatus.PENDING_PAYMENT);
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

    private JsonNode createPaymentSucceededEvent(String eventId, String bookingRef, String amount, String currency) {
        ObjectNode event = objectMapper.createObjectNode();
        event.put("eventId", eventId);
        event.put("type", "PaymentSucceeded");
        event.put("schemaVersion", 1);
        event.put("occurredAt", Instant.now().toString());
        event.put("aggregateId", bookingRef);
        event.put("correlationId", bookingRef);
        
        ObjectNode payload = objectMapper.createObjectNode();
        payload.put("bookingReference", bookingRef);
        payload.put("amount", amount);
        payload.put("currency", currency);
        event.set("payload", payload);
        
        return event;
    }

    private JsonNode createPaymentFailedEvent(String eventId, String bookingRef) {
        ObjectNode event = objectMapper.createObjectNode();
        event.put("eventId", eventId);
        event.put("type", "PaymentFailed");
        event.put("schemaVersion", 1);
        event.put("occurredAt", Instant.now().toString());
        event.put("aggregateId", bookingRef);
        event.put("correlationId", bookingRef);
        
        ObjectNode payload = objectMapper.createObjectNode();
        payload.put("bookingReference", bookingRef);
        event.set("payload", payload);
        
        return event;
    }

    @Test
    void succeeded_validPayment_transitionsToConfirmed() {
        // Given
        String eventId = "evt-123";
        String bookingRef = "BK-123";
        Booking booking = createPendingBooking(bookingRef);
        
        when(inbox.existsById(eventId)).thenReturn(false);
        when(bookings.findWithLinesByReference(bookingRef)).thenReturn(Optional.of(booking));
        when(inbox.saveAndFlush(any(ProcessedMessage.class))).thenAnswer(inv -> inv.getArgument(0));

        JsonNode event = createPaymentSucceededEvent(eventId, bookingRef, "100.00", "MAD");

        // When
        consumer.succeeded(event);

        // Then
        verify(inbox).existsById(eventId);
        verify(inbox).saveAndFlush(argThat(msg -> msg.getEventId().equals(eventId)));
        verify(bookings).findWithLinesByReference(bookingRef);
        verify(outbox).save(argThat(msg -> msg.getType().equals("BookingConfirmed")));
        assertThat(booking.getStatus()).isEqualTo(BookingStatus.CONFIRMED);
    }

    @Test
    void succeeded_duplicateEventId_skipsProcessing() {
        // Given
        String eventId = "evt-123";
        String bookingRef = "BK-123";
        
        when(inbox.existsById(eventId)).thenReturn(true); // Already processed

        JsonNode event = createPaymentSucceededEvent(eventId, bookingRef, "100.00", "MAD");

        // When
        consumer.succeeded(event);

        // Then
        verify(inbox).existsById(eventId);
        verify(inbox, never()).saveAndFlush(any());
        verify(bookings, never()).findWithLinesByReference(anyString());
        verify(outbox, never()).save(any());
    }

    @Test
    void succeeded_bookingNotFound_throwsException() {
        // Given
        String eventId = "evt-123";
        String bookingRef = "BK-NOTFOUND";
        
        when(inbox.existsById(eventId)).thenReturn(false);
        when(bookings.findWithLinesByReference(bookingRef)).thenReturn(Optional.empty());

        JsonNode event = createPaymentSucceededEvent(eventId, bookingRef, "100.00", "MAD");

        // When/Then
        assertThatThrownBy(() -> consumer.succeeded(event))
                .isInstanceOf(BookingException.class)
                .hasMessageContaining("Booking not found");
        
        // Should still save to inbox to prevent reprocessing
        verify(inbox).saveAndFlush(argThat(msg -> msg.getEventId().equals(eventId)));
    }

    @Test
    void succeeded_alreadyConfirmed_throwsConflict() {
        // Given
        String eventId = "evt-123";
        String bookingRef = "BK-123";
        Booking booking = createPendingBooking(bookingRef);
        booking.setStatus(BookingStatus.CONFIRMED);
        
        when(inbox.existsById(eventId)).thenReturn(false);
        when(bookings.findWithLinesByReference(bookingRef)).thenReturn(Optional.of(booking));

        JsonNode event = createPaymentSucceededEvent(eventId, bookingRef, "100.00", "MAD");

        // When/Then
        assertThatThrownBy(() -> consumer.succeeded(event))
                .isInstanceOf(BookingException.class)
                .hasMessageContaining("Late or invalid payment success requires reconciliation");
    }

    @Test
    void succeeded_expiredBooking_throwsConflict() {
        // Given
        String eventId = "evt-123";
        String bookingRef = "BK-123";
        Booking booking = createPendingBooking(bookingRef);
        booking.setExpiresAt(Instant.now().minusSeconds(100)); // Expired
        
        when(inbox.existsById(eventId)).thenReturn(false);
        when(bookings.findWithLinesByReference(bookingRef)).thenReturn(Optional.of(booking));

        JsonNode event = createPaymentSucceededEvent(eventId, bookingRef, "100.00", "MAD");

        // When/Then
        assertThatThrownBy(() -> consumer.succeeded(event))
                .isInstanceOf(BookingException.class)
                .hasMessageContaining("Late payment on expired booking requires reconciliation");
    }

    @Test
    void succeeded_amountMismatch_throwsConflict() {
        // Given
        String eventId = "evt-123";
        String bookingRef = "BK-123";
        Booking booking = createPendingBooking(bookingRef);
        
        when(inbox.existsById(eventId)).thenReturn(false);
        when(bookings.findWithLinesByReference(bookingRef)).thenReturn(Optional.of(booking));

        JsonNode event = createPaymentSucceededEvent(eventId, bookingRef, "50.00", "MAD"); // Wrong amount

        // When/Then
        assertThatThrownBy(() -> consumer.succeeded(event))
                .isInstanceOf(BookingException.class)
                .hasMessageContaining("Payment amount or currency does not match booking");
    }

    @Test
    void succeeded_currencyMismatch_throwsConflict() {
        // Given
        String eventId = "evt-123";
        String bookingRef = "BK-123";
        Booking booking = createPendingBooking(bookingRef);
        
        when(inbox.existsById(eventId)).thenReturn(false);
        when(bookings.findWithLinesByReference(bookingRef)).thenReturn(Optional.of(booking));

        JsonNode event = createPaymentSucceededEvent(eventId, bookingRef, "100.00", "EUR"); // Wrong currency

        // When/Then
        assertThatThrownBy(() -> consumer.succeeded(event))
                .isInstanceOf(BookingException.class)
                .hasMessageContaining("Payment amount or currency does not match booking");
    }

    @Test
    void failed_validPayment_staysPending() {
        // Given
        String eventId = "evt-123";
        String bookingRef = "BK-123";
        Booking booking = createPendingBooking(bookingRef);
        
        when(inbox.existsById(eventId)).thenReturn(false);
        when(bookings.findWithLinesByReference(bookingRef)).thenReturn(Optional.of(booking));
        when(inbox.saveAndFlush(any(ProcessedMessage.class))).thenAnswer(inv -> inv.getArgument(0));

        JsonNode event = createPaymentFailedEvent(eventId, bookingRef);

        // When
        consumer.failed(event);

        // Then
        verify(inbox).existsById(eventId);
        verify(inbox).saveAndFlush(argThat(msg -> msg.getEventId().equals(eventId)));
        verify(bookings).findWithLinesByReference(bookingRef);
        // Booking should stay in PENDING_PAYMENT (no outbox event for failed)
        assertThat(booking.getStatus()).isEqualTo(BookingStatus.PENDING_PAYMENT);
        verify(outbox, never()).save(any());
    }

    @Test
    void failed_duplicateEventId_skipsProcessing() {
        // Given
        String eventId = "evt-123";
        String bookingRef = "BK-123";
        
        when(inbox.existsById(eventId)).thenReturn(true);

        JsonNode event = createPaymentFailedEvent(eventId, bookingRef);

        // When
        consumer.failed(event);

        // Then
        verify(inbox).existsById(eventId);
        verify(inbox, never()).saveAndFlush(any());
        verify(bookings, never()).findWithLinesByReference(anyString());
    }

    @Test
    void failed_bookingNotFound_throwsException() {
        // Given
        String eventId = "evt-123";
        String bookingRef = "BK-NOTFOUND";
        
        when(inbox.existsById(eventId)).thenReturn(false);
        when(bookings.findWithLinesByReference(bookingRef)).thenReturn(Optional.empty());

        JsonNode event = createPaymentFailedEvent(eventId, bookingRef);

        // When/Then
        assertThatThrownBy(() -> consumer.failed(event))
                .isInstanceOf(BookingException.class)
                .hasMessageContaining("Booking not found");
    }

    @Test
    void failed_alreadyConfirmed_throwsConflict() {
        // Given
        String eventId = "evt-123";
        String bookingRef = "BK-123";
        Booking booking = createPendingBooking(bookingRef);
        booking.setStatus(BookingStatus.CONFIRMED);
        
        when(inbox.existsById(eventId)).thenReturn(false);
        when(bookings.findWithLinesByReference(bookingRef)).thenReturn(Optional.of(booking));

        JsonNode event = createPaymentFailedEvent(eventId, bookingRef);

        // When/Then
        assertThatThrownBy(() -> consumer.failed(event))
                .isInstanceOf(BookingException.class)
                .hasMessageContaining("Payment failure is invalid for this booking state");
    }
}
