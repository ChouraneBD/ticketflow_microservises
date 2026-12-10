package com.ticketflow.bookingservice.controllers;

import com.ticketflow.bookingservice.dto.request.CreateBookingRequest;
import com.ticketflow.bookingservice.dto.response.BookingResponse;
import com.ticketflow.bookingservice.dto.response.BookingStatisticsResponse;
import com.ticketflow.bookingservice.dto.response.PageResponse;
import com.ticketflow.bookingservice.clients.CustomerProfileClient;
import com.ticketflow.bookingservice.exceptions.ResourceNotFoundException;
import com.ticketflow.bookingservice.exceptions.UpstreamUnavailableException;
import com.ticketflow.bookingservice.service.BookingLifecycleService;
import feign.FeignException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import com.ticketflow.bookingservice.service.BookingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@Validated
@RestController
@RequestMapping("/api/v1/bookings")
@Tag(name = "Bookings", description = "Temporary ticket reservations and customer booking history")
public class BookingController {

    private final BookingService bookingService;
    private final BookingLifecycleService lifecycleService;
    private final CustomerProfileClient customers;

    public BookingController(BookingService bookingService, BookingLifecycleService lifecycleService, CustomerProfileClient customers) {
        this.bookingService = bookingService;
        this.lifecycleService = lifecycleService;
        this.customers = customers;
    }

    @PostMapping
    @Operation(summary = "Create a temporary booking",
            description = "Checks the published event and ticket tiers, atomically holds inventory, and returns a "
                    + "PENDING_PAYMENT booking with a configured expiry. Retry with the same customer and "
                    + "idempotencyKey to receive the original booking.",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    required = true, content = @Content(schema = @Schema(implementation = CreateBookingRequest.class),
                    examples = @ExampleObject(value = """
                            {"eventId":12,"customerId":42,"lines":[{"ticketTierId":31,"quantity":2}],
                             "idempotencyKey":"checkout-42-a81c4f"}
                            """))),
            responses = {
                    @ApiResponse(responseCode = "201", description = "Temporary booking created"),
                    @ApiResponse(responseCode = "400", description = "Invalid request"),
                    @ApiResponse(responseCode = "404", description = "Event or ticket tier not found"),
                    @ApiResponse(responseCode = "409", description = "Inventory, eligibility or idempotency conflict"),
                    @ApiResponse(responseCode = "503", description = "Event Service unavailable")
            })
    public ResponseEntity<BookingResponse> create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CreateBookingRequest request) {
        Long owner = customerId(jwt);
        if (request.customerId() != null) requireOwner(owner, request.customerId());
        BookingResponse created = BookingResponse.from(bookingService.create(
                new CreateBookingRequest(request.eventId(), owner, request.lines(), request.idempotencyKey())));
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}")
                .buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a booking by ID", description = "Returns booking and immutable price snapshots.")
    @ApiResponse(responseCode = "200", description = "Booking found")
    @ApiResponse(responseCode = "404", description = "Booking not found")
    public BookingResponse get(@AuthenticationPrincipal Jwt jwt, @PathVariable @Positive Long id) {
        var booking = bookingService.get(id);
        requireOwner(customerId(jwt), booking.getCustomerId());
        return BookingResponse.from(booking);
    }

    @GetMapping("/reference/{reference}")
    @Operation(summary = "Get a booking by its public reference")
    @ApiResponse(responseCode = "200", description = "Booking found")
    @ApiResponse(responseCode = "404", description = "Booking reference not found")
    public BookingResponse getByReference(@AuthenticationPrincipal Jwt jwt, @PathVariable String reference) {
        var booking = bookingService.getByReference(reference);
        requireOwner(customerId(jwt), booking.getCustomerId());
        return BookingResponse.from(booking);
    }

    @GetMapping("/customer/{customerId}")
    @Operation(summary = "List a customer's bookings",
            description = "Returns bookings for the authenticated customer.")
    public PageResponse<BookingResponse> listForCustomer(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable @Positive Long customerId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        requireOwner(customerId(jwt), customerId);
        return PageResponse.from(bookingService.listForCustomer(customerId, page, size).map(BookingResponse::from));
    }

    @GetMapping("/customer/{customerId}/statistics")
    @Operation(summary = "Summarize a customer's confirmed bookings")
    public BookingStatisticsResponse statisticsForCustomer(@AuthenticationPrincipal Jwt jwt, @PathVariable @Positive Long customerId) {
        requireOwner(customerId(jwt), customerId);
        return bookingService.statisticsForCustomer(customerId);
    }

    @PatchMapping("/{id}/cancel")
    public BookingResponse cancel(@AuthenticationPrincipal Jwt jwt, @PathVariable @Positive Long id) {
        return BookingResponse.from(lifecycleService.cancel(id, customerId(jwt)));
    }

    private Long customerId(Jwt jwt) {
        try {
            var profile = customers.current("Bearer " + jwt.getTokenValue());
            if (profile == null || profile.id() == null) {
                throw new UpstreamUnavailableException("Customer Service", null);
            }
            if (!"ACTIVE".equals(profile.status())) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
            return profile.id();
        } catch (FeignException.Forbidden | FeignException.Gone | FeignException.Conflict denied) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        } catch (FeignException unavailable) {
            throw new UpstreamUnavailableException("Customer Service", unavailable);
        }
    }

    private static void requireOwner(Long expected, Long actual) {
        if (!expected.equals(actual)) throw new ResourceNotFoundException("Booking not found");
    }
}
