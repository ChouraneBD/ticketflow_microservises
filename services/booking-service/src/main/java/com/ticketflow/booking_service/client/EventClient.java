package com.ticketflow.booking_service.client;

import com.ticketflow.booking_service.dto.EventResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "event-service")
public interface EventClient {
    @GetMapping("/api/v1/events/{id}")
    EventResponse getById(@PathVariable("id") Long id);
}