package com.ticketflow.booking_service.client;

import com.ticketflow.booking_service.dto.EventResponse;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import io.github.resilience4j.timelimiter.annotation.TimeLimiter;
import io.github.resilience4j.bulkhead.annotation.Bulkhead;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import java.util.concurrent.CompletableFuture;

@FeignClient(name = "event-service")
public interface EventClient {

    @GetMapping("/api/v1/events/{id}")
    @CircuitBreaker(name = "event-service", fallbackMethod = "fallbackGetById")
    @Retry(name = "event-service")
    @TimeLimiter(name = "event-service")
    @Bulkhead(name = "event-service", type = Bulkhead.Type.SEMAPHORE)
    CompletableFuture<EventResponse> getById(@PathVariable("id") Long id);

    default CompletableFuture<EventResponse> fallbackGetById(Long id, Exception ex) {
        throw new com.ticketflow.booking_service.exception.BookingException(
                org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE,
                "Event service is unavailable: " + ex.getMessage());
    }
}
