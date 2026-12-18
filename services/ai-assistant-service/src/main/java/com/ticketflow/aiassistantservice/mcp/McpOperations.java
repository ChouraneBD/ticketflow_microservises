package com.ticketflow.aiassistantservice.mcp;

public final class McpOperations {
    private McpOperations() {}

    public interface Events {
        Object searchPublicEvents(String keyword);
        Object getPublicEvent(Long eventId);
    }

    public interface Bookings {
        Object getMyBookings();
        Object getBookingStatus(String reference);
    }
}
