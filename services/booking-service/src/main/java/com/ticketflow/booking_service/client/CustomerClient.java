package com.ticketflow.booking_service.client;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import io.github.resilience4j.timelimiter.annotation.TimeLimiter;
import io.github.resilience4j.bulkhead.annotation.Bulkhead;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import java.util.concurrent.CompletableFuture;

/**
 * Feign client for Customer Service internal eligibility endpoint.
 * 
 * [WAITING FOR DEV 1] Contract pending - Customer Service (Dev 1) needs to provide:
 * GET /internal/customers/{id}/eligibility
 * 
 * Expected response:
 * - 200 OK: Customer is eligible for booking
 * - 403 FORBIDDEN: Customer is not eligible (blocked, suspended, etc.)
 * - 404 NOT FOUND: Customer does not exist
 * 
 * This client will replace WaitingCustomerEligibilityAdapter once the contract is finalized.
 */
@FeignClient(name = "customer-service")
public interface CustomerClient {

    @GetMapping("/internal/customers/{id}/eligibility")
    @CircuitBreaker(name = "customer-service", fallbackMethod = "fallbackCheckEligibility")
    @Retry(name = "customer-service")
    @TimeLimiter(name = "customer-service")
    @Bulkhead(name = "customer-service", type = Bulkhead.Type.SEMAPHORE)
    CompletableFuture<Void> checkEligibility(@PathVariable("id") String customerId);

    default CompletableFuture<Void> fallbackCheckEligibility(String customerId, Exception ex) {
        throw new com.ticketflow.booking_service.exception.BookingException(
                org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE,
                "Customer eligibility service is unavailable: " + ex.getMessage());
    }
}
