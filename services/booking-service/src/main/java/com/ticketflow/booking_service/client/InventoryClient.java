package com.ticketflow.booking_service.client;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import io.github.resilience4j.timelimiter.annotation.TimeLimiter;
import io.github.resilience4j.bulkhead.annotation.Bulkhead;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.PathVariable;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Feign client for Event Service internal inventory reserve/release endpoints.
 * 
 * [WAITING FOR DEV 2] Contract pending - Event Service (Dev 2) needs to provide:
 * 
 * POST /internal/events/{id}/reserve
 * Request: 
 *   {
 *     "operationId": "string (idempotency key)",
 *     "allocations": [
 *       {"eventId": 1, "ticketTierId": 1, "quantity": 2}
 *     ]
 *   }
 * Response: 200 OK or 409 Conflict (insufficient inventory)
 * 
 * POST /internal/events/{id}/release
 * Request:
 *   {
 *     "operationId": "string (idempotency key)",
 *     "allocations": [
 *       {"eventId": 1, "ticketTierId": 1, "quantity": 2}
 *     ]
 *   }
 * Response: 200 OK (idempotent - safe to retry)
 * 
 * Both operations MUST be idempotent based on operationId.
 * This client will replace WaitingInventoryAdapter once the contract is finalized.
 */
@FeignClient(name = "event-service", contextId = "inventoryClient")
public interface InventoryClient {

    record Allocation(Long eventId, Long ticketTierId, Integer quantity) {}
    
    record ReserveRequest(String operationId, List<Allocation> allocations) {}
    record ReleaseRequest(String operationId, List<Allocation> allocations) {}
    record ReserveResponse(boolean success, String reservedUntil) {}

    @PostMapping("/internal/events/{id}/reserve")
    @CircuitBreaker(name = "inventory-service", fallbackMethod = "fallbackReserve")
    @Retry(name = "inventory-service")
    @TimeLimiter(name = "inventory-service")
    @Bulkhead(name = "inventory-service", type = Bulkhead.Type.SEMAPHORE)
    CompletableFuture<ReserveResponse> reserve(@PathVariable("id") Long eventId, @RequestBody ReserveRequest request);

    @PostMapping("/internal/events/{id}/release")
    @CircuitBreaker(name = "inventory-service", fallbackMethod = "fallbackRelease")
    @Retry(name = "inventory-service")
    @TimeLimiter(name = "inventory-service")
    @Bulkhead(name = "inventory-service", type = Bulkhead.Type.SEMAPHORE)
    CompletableFuture<Void> release(@PathVariable("id") Long eventId, @RequestBody ReleaseRequest request);

    default CompletableFuture<ReserveResponse> fallbackReserve(Long eventId, ReserveRequest request, Exception ex) {
        throw new com.ticketflow.booking_service.exception.BookingException(
                org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE,
                "Inventory reservation service is unavailable: " + ex.getMessage());
    }

    default CompletableFuture<Void> fallbackRelease(Long eventId, ReleaseRequest request, Exception ex) {
        throw new com.ticketflow.booking_service.exception.BookingException(
                org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE,
                "Inventory release service is unavailable: " + ex.getMessage());
    }
}
