package com.ticketflow.bookingservice.clients;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;

@FeignClient(name = "customer-service")
public interface CustomerProfileClient {
    @GetMapping("/api/v1/me")
    Profile current(@RequestHeader("Authorization") String authorization);

    record Profile(Long id, String status) {}
}
