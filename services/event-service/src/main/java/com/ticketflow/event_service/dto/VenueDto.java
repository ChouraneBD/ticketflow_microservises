package com.ticketflow.event_service.dto;

public record VenueDto(Long id, String name, String city, String address, Integer maxCapacity) {
}