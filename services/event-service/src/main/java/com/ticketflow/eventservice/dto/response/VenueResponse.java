package com.ticketflow.eventservice.dto.response;

import com.ticketflow.eventservice.entities.Venue;

public record VenueResponse(Long id, String name, String address, String city,
                            String country, String description, int capacity) {
    public static VenueResponse from(Venue venue) {
        return new VenueResponse(venue.getId(), venue.getName(), venue.getAddress(), venue.getCity(),
                venue.getCountry(), venue.getDescription(), venue.getCapacity());
    }
}
