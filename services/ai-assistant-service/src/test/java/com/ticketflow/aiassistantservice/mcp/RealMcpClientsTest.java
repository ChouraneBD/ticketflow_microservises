package com.ticketflow.aiassistantservice.mcp;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.support.StaticListableBeanFactory;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class RealMcpClientsTest {
    private HttpServer server;
    private String base;
    private final AtomicInteger calls = new AtomicInteger();
    private final AtomicReference<String> lastQuery = new AtomicReference<>();
    private final RealMcpClients clients = new RealMcpClients();

    @BeforeEach
    void start() throws Exception {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            calls.incrementAndGet();
            String path = exchange.getRequestURI().getPath();
            lastQuery.set(exchange.getRequestURI().getQuery());
            String body = switch (path) {
                case "/api/v1/events" -> """
                    [{"id":1,"name":"Concert Casablanca"},{"id":2,"name":"Festival Rabat"}]
                    """;
                case "/api/v1/events/1" -> """
                    {"id":1,"name":"Concert Casablanca"}
                    """;
                case "/internal/bookings" -> """
                    [{"reference":"BK-001","status":"CONFIRMED","customerId":"client-001"}]
                    """;
                case "/internal/bookings/BK-001" -> """
                    {"reference":"BK-001","status":"CONFIRMED","customerId":"client-001"}
                    """;
                case "/internal/bookings/BK-003" -> """
                    {"reference":"BK-003","status":"CANCELLED","customerId":"client-002"}
                    """;
                default -> null;
            };
            byte[] bytes = (body == null ? "{}" : body).getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(body == null ? 404 : 200, bytes.length);
            try (var out = exchange.getResponseBody()) { out.write(bytes); }
        });
        server.start();
        base = "http://127.0.0.1:" + server.getAddress().getPort();
    }

    @AfterEach
    void stop() { if (server != null) server.stop(0); }

    private McpOperations.Bookings bookings(McpCustomerIdentity identity) {
        var beans = new StaticListableBeanFactory();
        if (identity != null) beans.addBean("identity", identity);
        return clients.realMcpBookings(base, beans.getBeanProvider(McpCustomerIdentity.class));
    }

    @Test
    void publicSearchAndDetail() {
        var events = clients.realMcpEvents(base);
        var rows = (List<?>) events.searchPublicEvents("concert");
        assertEquals(1, rows.size());
        assertEquals("Concert Casablanca", ((Map<?, ?>) rows.getFirst()).get("name"));
        assertEquals("Concert Casablanca", ((Map<?, ?>) events.getPublicEvent(1L)).get("name"));
        assertThrows(IllegalArgumentException.class, () -> events.getPublicEvent(999L));
    }

    @Test
    void deniesMissingIdentityBeforeHttpCall() {
        var api = bookings(null);
        assertThrows(IllegalStateException.class, api::getMyBookings);
        assertThrows(IllegalStateException.class, () -> api.getBookingStatus("BK-001"));
        assertEquals(0, calls.get());
    }

    @Test
    void usesTrustedIdentityAndReturnsLimitedBookingFields() {
        var api = bookings(() -> "client-001");
        var rows = (List<?>) api.getMyBookings();
        assertEquals("customerId=client-001", lastQuery.get());
        assertEquals(1, rows.size());
        var row = (Map<?, ?>) api.getBookingStatus("BK-001");
        assertEquals("customerId=client-001", lastQuery.get());
        assertEquals("CONFIRMED", row.get("status"));
        assertFalse(row.containsKey("customerId"));
    }

    @Test
    void rejectsOtherCustomersBooking() {
        var api = bookings(() -> "client-001");
        assertThrows(IllegalArgumentException.class, () -> api.getBookingStatus("BK-003"));
    }

    @Test
    void resolvesIdentityForEachInvocation() {
        var current = new AtomicReference<>("client-001");
        var api = bookings(current::get);
        api.getBookingStatus("BK-001");
        current.set("client-002");
        api.getBookingStatus("BK-003");
        assertEquals("customerId=client-002", lastQuery.get());
        current.set(null);
        assertThrows(IllegalStateException.class, api::getMyBookings);
        assertEquals(2, calls.get());
    }
}
