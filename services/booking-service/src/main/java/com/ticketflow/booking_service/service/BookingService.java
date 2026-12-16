package com.ticketflow.booking_service.service;

import com.ticketflow.booking_service.client.EventClient;
import com.ticketflow.booking_service.client.CustomerClient;
import com.ticketflow.booking_service.client.InventoryClient;
import com.ticketflow.booking_service.dto.EventResponse;
import com.ticketflow.booking_service.dto.BookingCreateRequest;
import com.ticketflow.booking_service.dto.BookingResponse;
import com.ticketflow.booking_service.entities.*;
import com.ticketflow.booking_service.repositorys.*;
import com.ticketflow.booking_service.exception.BookingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.stereotype.Service;
import org.springframework.util.Assert;

@Service
public class BookingService {

    private final EventClient eventClient;
    private final CustomerClient customerClient;
    private final InventoryClient inventoryClient;
    private final BookingRepository bookings;
    private final OutboxRepository outbox;
    private final ObjectMapper mapper;
    private final InventoryReleaseService releaseService;

    public BookingService(EventClient eventClient, CustomerClient customerClient, InventoryClient inventoryClient,
                          BookingRepository bookings, OutboxRepository outbox,
                          ObjectMapper mapper, InventoryReleaseService releaseService) {
        this.eventClient = eventClient;
        this.customerClient = customerClient;
        this.inventoryClient = inventoryClient;
        this.bookings = bookings;
        this.outbox = outbox;
        this.mapper = mapper;
        this.releaseService = releaseService;
    }

    @Transactional
    public BookingResponse create(BookingCreateRequest request, String customerId, String key) {
        if (key == null || key.isBlank()) {
            throw BookingException.badRequest("Idempotency-Key header is required");
        }
        if (key.length() > 200) {
            throw BookingException.badRequest("Idempotency-Key must be at most 200 characters");
        }

        String hash = hash(request);
        Optional<Booking> prior = bookings.findByIdempotencyKey(key);
        if (prior.isPresent()) {
            return replay(prior.get(), hash);
        }

        // Check customer eligibility
        checkCustomerEligibility(customerId);

        Booking booking = new Booking();
        booking.setReference(generateBookingReference());
        booking.setCustomerId(customerId);
        booking.setStatus(BookingStatus.PENDING_PAYMENT);
        booking.setIdempotencyKey(key);
        booking.setRequestHash(hash);
        booking.setExpiresAt(Instant.now().plusSeconds(900)); // 15 minutes

        String currency = null;
        BigDecimal total = BigDecimal.ZERO;
        List<InventoryClient.Allocation> allocations = new ArrayList<>();

        for (var req : request.lines()) {
            EventResponse event = fetchEventWithPricing(req.eventId());
            
            EventResponse.TicketTier tier = findTicketTier(event, req.ticketTierId());
            if (tier == null || tier.getUnitPrice() == null || tier.getCurrency() == null) {
                throw BookingException.conflict("Ticket tier or authoritative price was not found");
            }
            
            if (currency != null && !currency.equals(tier.getCurrency())) {
                throw BookingException.badRequest("A booking cannot contain multiple currencies");
            }
            
            currency = tier.getCurrency();
            booking.addLine(new BookingLine(req.eventId(), req.ticketTierId(), req.quantity(), tier.getUnitPrice()));
            total = total.add(tier.getUnitPrice().multiply(BigDecimal.valueOf(req.quantity())));
            allocations.add(new InventoryClient.Allocation(req.eventId(), req.ticketTierId(), req.quantity()));
        }

        booking.setCurrency(currency);
        booking.setTotalAmount(total);

        // Reserve inventory - [WAITING FOR DEV 2] Real reserve API contract pending
        // InventoryClient.reserve() will replace this once Dev 2 delivers the contract
        reserveInventory(key, allocations);

        try {
            Booking saved = bookings.saveAndFlush(booking);
            appendOutboxEvent("BookingCreated", saved, Map.of());
            return BookingResponse.from(saved);
        } catch (RuntimeException failure) {
            // [WAITING FOR DEV 2] Release contract pending; queue compensation for reconciliation
            releaseService.queue("compensate-" + key, booking.getReference(), allocations);
            throw BookingException.unavailable("Booking persistence failed after reservation; inventory compensation is queued");
        }
    }

    private void checkCustomerEligibility(String customerId) {
        try {
            // [WAITING FOR DEV 1] CustomerClient.checkEligibility() will be used once Dev 1 delivers the contract
            // Currently using CompletableFuture.join() for synchronous call
            customerClient.checkEligibility(customerId).join();
        } catch (Exception ex) {
            // Unwrap completion exception to get the actual cause
            Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
            if (cause instanceof BookingException) {
                throw (BookingException) cause;
            }
            throw BookingException.unavailable("Customer eligibility service is unavailable: " + cause.getMessage());
        }
    }

    private EventResponse fetchEventWithPricing(Long eventId) {
        try {
            // EventClient.getById() returns CompletableFuture due to @TimeLimiter
            return eventClient.getById(eventId).join();
        } catch (Exception ex) {
            Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
            if (cause instanceof BookingException) {
                throw (BookingException) cause;
            }
            throw BookingException.unavailable("Event pricing service is unavailable: " + cause.getMessage());
        }
    }

    private EventResponse.TicketTier findTicketTier(EventResponse event, Long ticketTierId) {
        if (event.getTicketTiers() == null) {
            return null;
        }
        return event.getTicketTiers().stream()
                .filter(t -> Objects.equals(t.getId(), ticketTierId))
                .findFirst()
                .orElse(null);
    }

    private void reserveInventory(String operationId, List<InventoryClient.Allocation> allocations) {
        try {
            // Group allocations by eventId since the reserve endpoint is per-event
            Map<Long, List<InventoryClient.Allocation>> byEvent = allocations.stream()
                    .collect(Collectors.groupingBy(InventoryClient.Allocation::eventId));

            for (Map.Entry<Long, List<InventoryClient.Allocation>> entry : byEvent.entrySet()) {
                InventoryClient.ReserveRequest request = new InventoryClient.ReserveRequest(operationId, entry.getValue());
                InventoryClient.ReserveResponse response = inventoryClient.reserve(entry.getKey(), request).join();
                
                if (!response.success()) {
                    throw BookingException.conflict("Insufficient inventory for event " + entry.getKey());
                }
            }
        } catch (Exception ex) {
            Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
            if (cause instanceof BookingException) {
                throw (BookingException) cause;
            }
            throw BookingException.unavailable("Inventory reservation failed: " + cause.getMessage());
        }
    }

    private void releaseInventory(String operationId, List<InventoryClient.Allocation> allocations) {
        try {
            Map<Long, List<InventoryClient.Allocation>> byEvent = allocations.stream()
                    .collect(Collectors.groupingBy(InventoryClient.Allocation::eventId));

            for (Map.Entry<Long, List<InventoryClient.Allocation>> entry : byEvent.entrySet()) {
                InventoryClient.ReleaseRequest request = new InventoryClient.ReleaseRequest(operationId, entry.getValue());
                inventoryClient.release(entry.getKey(), request).join();
            }
        } catch (Exception ex) {
            Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
            if (cause instanceof BookingException) {
                throw (BookingException) cause;
            }
            // Log but don't throw - release failures are handled by retry mechanism
            // [WAITING FOR DEV 2] Release contract pending; this will be replaced with real implementation
            System.err.println("WARNING: Inventory release failed for operation " + operationId + ": " + cause.getMessage());
        }
    }

    private String generateBookingReference() {
        return "BK-" + UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase(Locale.ROOT);
    }

    private BookingResponse replay(Booking b, String hash) {
        if (!b.getRequestHash().equals(hash)) {
            throw BookingException.conflict("Idempotency key was already used with a different request");
        }
        return BookingResponse.from(bookings.findWithLinesByReference(b.getReference()).orElse(b));
    }

    private String hash(Object request) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(mapper.writeValueAsBytes(request)));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private void appendOutboxEvent(String type, Booking booking, Map<String, Object> data) {
        try {
            Map<String, Object> payload = Map.of(
                "booking", BookingResponse.from(booking),
                "data", data
            );
            String body = mapper.writeValueAsString(Map.of(
                "eventId", UUID.randomUUID().toString(),
                "type", type,
                "schemaVersion", 1,
                "occurredAt", Instant.now(),
                "aggregateId", booking.getReference(),
                "correlationId", booking.getReference(),
                "payload", payload
            ));
            outbox.save(new OutboxMessage(type, booking.getReference(), body));
        } catch (Exception e) {
            throw new IllegalStateException("Could not serialize booking event", e);
        }
    }

    @Transactional(readOnly = true)
    public Page<BookingResponse> mine(String customer, Pageable pageable) {
        return bookings.findAllByCustomerId(customer, pageable).map(BookingResponse::from);
    }

    @Transactional(readOnly = true)
    public BookingResponse getMine(String ref, String customer) {
        return BookingResponse.from(bookings.findWithLinesByReferenceAndCustomerId(ref, customer)
                .orElseThrow(() -> new BookingException(HttpStatus.NOT_FOUND, "Booking not found")));
    }

    @Transactional
    public BookingResponse cancel(String ref, String customer) {
        Booking b = bookings.findWithLinesByReferenceAndCustomerId(ref, customer)
                .orElseThrow(() -> new BookingException(HttpStatus.NOT_FOUND, "Booking not found"));

        if (b.getStatus() == BookingStatus.CANCELLED) {
            return BookingResponse.from(b);
        }

        if (b.getStatus() != BookingStatus.PENDING_PAYMENT) {
            throw BookingException.conflict("Booking cannot be cancelled in its current state");
        }

        var allocations = b.getLines().stream()
                .map(l -> new InventoryClient.Allocation(l.getEventId(), l.getTicketTierId(), l.getQuantity()))
                .toList();

        // [WAITING FOR DEV 2] Release API contract pending; InventoryClient.release() will be used once ready
        releaseInventory("cancel-" + b.getReference(), allocations);
        
        b.setStatus(BookingStatus.CANCELLED);
        appendOutboxEvent("BookingCancelled", b, Map.of());
        return BookingResponse.from(b);
    }

    @Transactional
    public void expireDue() {
        Instant now = Instant.now();
        for (Booking candidate : bookings.findExpired(BookingStatus.PENDING_PAYMENT, now, PageRequest.of(0, 100))) {
            int changed = bookings.transitionExpired(candidate.getId(), BookingStatus.PENDING_PAYMENT, BookingStatus.EXPIRED, now);
            if (changed == 0) {
                continue;
            }
            
            Booking b = bookings.findWithLinesByReference(candidate.getReference()).orElse(candidate);
            appendOutboxEvent("BookingExpired", b, Map.of());
            
            var allocations = b.getLines().stream()
                    .map(l -> new InventoryClient.Allocation(l.getEventId(), l.getTicketTierId(), l.getQuantity()))
                    .toList();
            
            releaseService.queue("expire-" + b.getReference(), b.getReference(), allocations);
        }
    }

    @Transactional
    public void paymentSucceeded(String reference, BigDecimal amount, String currency) {
        Booking b = bookings.findWithLinesByReference(reference)
                .orElseThrow(() -> new BookingException(HttpStatus.NOT_FOUND, "Booking not found"));

        if (b.getStatus() != BookingStatus.PENDING_PAYMENT) {
            throw BookingException.conflict("Late or invalid payment success requires reconciliation");
        }

        if (b.getExpiresAt().isBefore(Instant.now())) {
            throw BookingException.conflict("Late payment on expired booking requires reconciliation");
        }

        if (b.getTotalAmount().compareTo(amount) != 0 || !b.getCurrency().equals(currency)) {
            throw BookingException.conflict("Payment amount or currency does not match booking");
        }

        b.setStatus(BookingStatus.CONFIRMED);
        appendOutboxEvent("BookingConfirmed", b, Map.of());
    }

    @Transactional
    public void paymentFailed(String reference) {
        Booking b = bookings.findWithLinesByReference(reference)
                .orElseThrow(() -> new BookingException(HttpStatus.NOT_FOUND, "Booking not found"));

        if (b.getStatus() != BookingStatus.PENDING_PAYMENT) {
            throw BookingException.conflict("Payment failure is invalid for this booking state");
        }
        // Booking stays in PENDING_PAYMENT - will be expired by scheduler or retried
    }

    @Transactional(readOnly = true)
    public BookingResponse internal(String ref, String customer) {
        return getMine(ref, customer);
    }
}
