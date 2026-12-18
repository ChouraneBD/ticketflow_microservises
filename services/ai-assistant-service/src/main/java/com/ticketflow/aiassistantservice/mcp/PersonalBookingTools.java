package com.ticketflow.aiassistantservice.mcp;

import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@Profile("mock & !mcp-real")
public class PersonalBookingTools implements McpOperations.Bookings {

    @Value("${ticketflow.mcp.mock-customer-id:}")
    private String customerId;

    public record BookingDto(
            String reference,
            String eventName,
            String status
    ) {}

    private record OwnedBooking(
            String owner,
            BookingDto booking
    ) {}

    private final List<OwnedBooking> bookings = List.of(
            new OwnedBooking("client-001",
                new BookingDto("BK-001",
                    "Concert Casablanca", "CONFIRMED")),

            new OwnedBooking("client-001",
                new BookingDto("BK-002",
                    "Festival Rabat", "PENDING_PAYMENT")),

            new OwnedBooking("client-002",
                new BookingDto("BK-003",
                    "Conference Java", "CANCELLED"))
    );

    private String requireCustomer() {
        if (customerId == null || customerId.isBlank()) {
            throw new IllegalStateException(
                "Customer account is not linked");
        }
        return customerId;
    }

    public List<BookingDto> getMyBookings() {
        String owner = requireCustomer();

        return bookings.stream()
                .filter(b -> b.owner().equals(owner))
                .map(OwnedBooking::booking)
                .toList();
    }

    public BookingDto getBookingStatus(
            @McpToolParam(
                description = "Booking reference",
                required = true
            ) String reference) {

        String owner = requireCustomer();

        return bookings.stream()
                .filter(b -> b.owner().equals(owner))
                .map(OwnedBooking::booking)
                .filter(b -> b.reference().equals(reference))
                .findFirst()
                .orElseThrow(() ->
                    new IllegalArgumentException(
                        "Booking not found"));
    }
}
