package com.ticketflow.aiassistantservice.mcp;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;

@Configuration(proxyBeanMethods = false)
@Profile("mcp-real & !mock")
public class RealMcpClients {

    @Bean
    McpOperations.Events realMcpEvents(
            @Value("${ticketflow.mcp.event-base-url:http://127.0.0.1:8083}") String base) {
        RestClient client = client(base);
        return new McpOperations.Events() {
            @Override
            public Object searchPublicEvents(String keyword) {
                Object body = read(() -> client.get().uri("/api/v1/events")
                        .retrieve().body(Object.class), "Event");
                String term = keyword.toLowerCase(Locale.ROOT);
                return rows(body).stream()
                        .filter(row -> row instanceof Map<?, ?>)
                        .map(row -> (Map<?, ?>) row)
                        .filter(row -> contains(row.get("name"), term)
                                || contains(row.get("title"), term))
                        .toList();
            }

            @Override
            public Object getPublicEvent(Long eventId) {
                return read(() -> client.get().uri("/api/v1/events/{id}", eventId)
                        .retrieve().body(Object.class), "Event");
            }
        };
    }

    @Bean
    McpOperations.Bookings realMcpBookings(
            @Value("${ticketflow.mcp.booking-base-url:http://127.0.0.1:8082}") String base,
            ObjectProvider<McpCustomerIdentity> identityProvider) {
        RestClient client = client(base);
        return new McpOperations.Bookings() {
            private String requireCustomer() {
                McpCustomerIdentity identity = identityProvider.getIfAvailable();
                String customer = identity == null ? null : identity.currentCustomerId();
                if (customer == null || customer.isBlank()) {
                    throw new IllegalStateException("Customer account is not linked");
                }
                return customer;
            }

            @Override
            public Object getMyBookings() {
                String customer = requireCustomer();
                Object body = read(() -> client.get().uri(b -> b.path("/internal/bookings")
                        .queryParam("customerId", "{customerId}").build(customer))
                        .retrieve().body(Object.class), "Booking");
                return rows(body).stream().map(row -> bookingView(row, customer)).toList();
            }

            @Override
            public Object getBookingStatus(String reference) {
                String customer = requireCustomer();
                Object body = read(() -> client.get().uri(b -> b.path("/internal/bookings/{ref}")
                        .queryParam("customerId", "{customerId}").build(reference, customer))
                        .retrieve().body(Object.class), "Booking");
                return bookingView(body, customer);
            }
        };
    }

    private static RestClient client(String base) {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(3000);
        factory.setReadTimeout(5000);
        return RestClient.builder().baseUrl(base).requestFactory(factory).build();
    }

    private static boolean contains(Object value, String term) {
        return value instanceof String s && s.toLowerCase(Locale.ROOT).contains(term);
    }

    private static List<?> rows(Object body) {
        if (body instanceof List<?> list) return list;
        if (body instanceof Map<?, ?> map && map.get("content") instanceof List<?> list) return list;
        throw new IllegalStateException("Unexpected upstream response");
    }

    private static Map<String, Object> bookingView(Object body, String customer) {
        if (!(body instanceof Map<?, ?> row)) {
            throw new IllegalStateException("Unexpected booking response");
        }
        if (row.containsKey("customerId") && !customer.equals(row.get("customerId"))) {
            throw new IllegalArgumentException("Booking not found");
        }
        Object ref = row.containsKey("reference") ? row.get("reference") : row.get("bookingReference");
        Object status = row.get("status");
        if (!(ref instanceof String) || !(status instanceof String)) {
            throw new IllegalStateException("Unexpected booking response");
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("reference", ref);
        result.put("status", status);
        if (row.get("eventName") instanceof String name) result.put("eventName", name);
        return result;
    }

    private static Object read(Supplier<Object> request, String resource) {
        try {
            Object body = request.get();
            if (body == null) throw new IllegalStateException(resource + " service returned no data");
            return body;
        } catch (RestClientResponseException e) {
            if (e.getStatusCode().value() == 404 || e.getStatusCode().value() == 403) {
                throw new IllegalArgumentException(resource + " not found");
            }
            throw new IllegalStateException(resource + " service unavailable");
        } catch (RestClientException e) {
            throw new IllegalStateException(resource + " service unavailable");
        }
    }
}
