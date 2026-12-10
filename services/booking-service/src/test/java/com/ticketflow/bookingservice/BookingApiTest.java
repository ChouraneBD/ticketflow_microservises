package com.ticketflow.bookingservice;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ticketflow.bookingservice.clients.EventServiceClient;
import com.ticketflow.bookingservice.clients.dto.EventServiceEventResponse;
import com.ticketflow.bookingservice.clients.dto.EventServiceTicketTierResponse;
import com.ticketflow.bookingservice.service.BookingExpirationService;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import org.apache.kafka.clients.admin.AdminClient;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.errors.TopicExistsException;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.kafka.KafkaContainer;
import com.ticketflow.bookingservice.service.BookingOutbox;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import com.ticketflow.bookingservice.clients.CustomerProfileClient;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import com.ticketflow.bookingservice.PostgresSupport;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@ActiveProfiles("test")
@SpringBootTest(properties = {
        "eureka.client.enabled=false",
        "ticketflow.booking.hold-duration=PT0.2S",
        "ticketflow.booking.events.poll-delay=PT1H",
        "ticketflow.booking.expiration-scan-interval=PT1H"})
@AutoConfigureMockMvc
class BookingApiTest extends PostgresSupport {

    private static final KafkaContainer KAFKA = new KafkaContainer("apache/kafka-native:3.8.0");

    @DynamicPropertySource
    static void kafka(DynamicPropertyRegistry registry) {
        KAFKA.start();
        registry.add("spring.kafka.bootstrap-servers", KAFKA::getBootstrapServers);
    }

    @Autowired BookingOutbox outbox;
    @Autowired JdbcTemplate jdbc;

    private static final AtomicLong IDS = new AtomicLong(1000);

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    CustomerProfileClient customers;

    private RequestPostProcessor customer(long id) {
        String token = "fixture-" + id;
        org.mockito.Mockito.when(customers.current("Bearer " + token))
                .thenReturn(new CustomerProfileClient.Profile(id, "ACTIVE"));
        return jwt().jwt(jwt -> jwt.tokenValue(token)).authorities(new SimpleGrantedAuthority("ROLE_CLIENT"));
    }

    @MockitoBean
    EventServiceClient events;

    @Autowired
    TestClock clock;

    @Autowired
    BookingExpirationService expirationService;

    @BeforeEach
    void setClock() {
        clock.now.set(Instant.now());
    }

    private long prepareCatalog(int quantity) {
        long eventId = IDS.incrementAndGet();
        long tierId = eventId + 100_000;
        Instant start = Instant.now().plusSeconds(3600);
        when(events.getEvent(eventId)).thenReturn(new EventServiceEventResponse(eventId, "Jazz night",
                start, null, start.plusSeconds(7200), "PUBLISHED", quantity, List.of()));
        when(events.getTicketTier(eventId, tierId)).thenReturn(new EventServiceTicketTierResponse(tierId,
                "Standard", new BigDecimal("125.50"), quantity, Instant.now().minusSeconds(10),
                start.minusSeconds(30), eventId));
        return eventId;
    }

    private String request(long eventId, long tierId, int quantity, long customerId, String key) {
        return """
                {"eventId":%d,"customerId":%d,"lines":[{"ticketTierId":%d,"quantity":%d}],
                 "idempotencyKey":"%s"}
                """.formatted(eventId, customerId, tierId, quantity, key);
    }

    private String key() {
        return "booking-" + UUID.randomUUID();
    }

    private String create(long eventId, long tierId, int quantity, long customerId, String key) throws Exception {
        return mockMvc.perform(post("/api/v1/bookings").with(customer(customerId)).contentType(MediaType.APPLICATION_JSON)
                        .content(request(eventId, tierId, quantity, customerId, key)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
    }

    @Test
    void createsSnapshotsIdempotentlyAndReportsPerTierStock() throws Exception {
        long eventId = prepareCatalog(5);
        long tierId = eventId + 100_000;
        String key = key();
        String body = request(eventId, tierId, 2, 42, key);

        String first = mockMvc.perform(post("/api/v1/bookings").with(customer(42)).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.status").value("PENDING_PAYMENT"))
                .andExpect(jsonPath("$.lines[0].eventTitle").value("Jazz night"))
                .andExpect(jsonPath("$.lines[0].ticketTierName").value("Standard"))
                .andExpect(jsonPath("$.lines[0].unitPrice").value(125.5))
                .andExpect(jsonPath("$.totalAmount").value(251.0))
                .andReturn().getResponse().getContentAsString();

        String originalReference = com.jayway.jsonpath.JsonPath.read(first, "$.bookingReference");
        mockMvc.perform(post("/api/v1/bookings").with(customer(42)).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.bookingReference").value((Object) originalReference));
        mockMvc.perform(post("/api/v1/bookings").with(customer(42)).contentType(MediaType.APPLICATION_JSON)
                        .content(request(eventId, tierId, 3, 42, key)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.path").value("/api/v1/bookings"));
        mockMvc.perform(get("/api/v1/inventory/events/{eventId}/ticket-tiers/{tierId}", eventId, tierId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalQuantity").value(5))
                .andExpect(jsonPath("$.reservedQuantity").value(2))
                .andExpect(jsonPath("$.availableQuantity").value(3));
    }

    @Test
    void kafkaFailureRetainsCommittedBookingAndRetriesWithTheSameEventId() throws Exception {
        try (var admin = AdminClient.create(Map.of("bootstrap.servers", KAFKA.getBootstrapServers()))) {
            try {
                admin.createTopics(List.of(new NewTopic("ticketflow.booking.v1", 1, (short) 1))).all().get();
            } catch (ExecutionException exception) {
                if (!(exception.getCause() instanceof TopicExistsException)) {
                    throw exception;
                }
            }
        }
        long eventId = prepareCatalog(2);
        int bookingId = com.jayway.jsonpath.JsonPath.read(create(eventId, eventId + 100_000, 1, 51, key()), "$.id");
        long event = jdbc.queryForObject(
                "SELECT id FROM ticketflow_booking_outbox WHERE booking_id = ?", Long.class, bookingId);
        @SuppressWarnings("unchecked")
        KafkaTemplate<String, String> unavailable = org.mockito.Mockito.mock(KafkaTemplate.class);
        when(unavailable.send(org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.anyString())).thenReturn(CompletableFuture.failedFuture(
                        new org.apache.kafka.common.errors.TimeoutException("fixture broker unavailable")));
        new BookingOutbox(jdbc, unavailable).publishPending();
        assertThat(jdbc.queryForObject(
                "SELECT id FROM ticketflow_booking_outbox WHERE booking_id = ?", Long.class, bookingId))
                .isEqualTo(event);

        try (var consumer = new KafkaConsumer<>(Map.of("bootstrap.servers", KAFKA.getBootstrapServers(),
                    "group.id", UUID.randomUUID().toString(), "auto.offset.reset", "earliest"),
                    new StringDeserializer(), new StringDeserializer())) {
            consumer.subscribe(List.of("ticketflow.booking.v1"));
            for (int batch = 0; batch < 3; batch++) outbox.publishPending();
            assertThat(jdbc.queryForObject(
                    "SELECT COUNT(*) FROM ticketflow_booking_outbox WHERE id = ?", Long.class, event))
                    .isZero();
            var deadline = Instant.now().plusSeconds(15);
            boolean delivered = false;
            while (!delivered && Instant.now().isBefore(deadline)) {
                for (var message : consumer.poll(Duration.ofMillis(300))) {
                    if (message.key().equals(Integer.toString(bookingId)) && message.value().contains("booking-" + event + "\"")) {
                        assertThat(message.value()).contains("BookingCreated");
                        delivered = true;
                    }
                }
            }
            assertThat(delivered).isTrue();
        }
    }

    @Test
    void onlyOwnerCanReadAndCancelAndCancellationIsIdempotent() throws Exception {
        long eventId = prepareCatalog(4);
        int id = com.jayway.jsonpath.JsonPath.read(create(eventId, eventId + 100_000, 2, 55, key()), "$.id");
        mockMvc.perform(get("/api/v1/bookings/{id}", id).with(customer(56)))
                .andExpect(status().isNotFound());
        mockMvc.perform(patch("/api/v1/bookings/{id}/cancel", id).with(customer(56)))
                .andExpect(status().isNotFound());
        mockMvc.perform(patch("/api/v1/internal/bookings/{id}/confirm", id).with(customer(55)))
                .andExpect(status().isForbidden());
        for (int repeat = 0; repeat < 2; repeat++) {
            mockMvc.perform(patch("/api/v1/bookings/{id}/cancel", id).with(customer(55)))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CANCELLED"));
        }
        mockMvc.perform(get("/api/v1/inventory/events/{eventId}", eventId))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].reservedQuantity").value(0));
    }

    @Test
    void expiredReservationsReleaseTheirStockAndCannotBeConfirmed() throws Exception {
        long eventId = prepareCatalog(2);
        long tierId = eventId + 100_000;
        int id = com.jayway.jsonpath.JsonPath.read(create(eventId, tierId, 1, 77, key()), "$.id");
        clock.now.updateAndGet(now -> now.plusSeconds(1));

        assertThat(expirationService.expire((long) id)).isTrue();
        mockMvc.perform(get("/api/v1/bookings/{id}", id).with(customer(77)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("EXPIRED"));
        mockMvc.perform(get("/api/v1/inventory/events/{eventId}/ticket-tiers/{tierId}", eventId, tierId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reservedQuantity").value(0))
                .andExpect(jsonPath("$.availableQuantity").value(2));
    }

    @Test
    void rejectsUnpublishedEventsAndUnavailableTicketTiers() throws Exception {
        long eventId = IDS.incrementAndGet();
        long tierId = eventId + 100_000;
        Instant start = Instant.now().plusSeconds(3600);
        when(events.getEvent(eventId)).thenReturn(new EventServiceEventResponse(eventId, "Draft event",
                start, start, start.plusSeconds(7200), "DRAFT", 10, List.of()));
        mockMvc.perform(post("/api/v1/bookings").with(customer(90)).contentType(MediaType.APPLICATION_JSON)
                        .content(request(eventId, tierId, 1, 90, key())))
                .andExpect(status().isConflict());

        long otherEvent = prepareCatalog(10);
        long otherTier = otherEvent + 100_000;
        when(events.getTicketTier(otherEvent, otherTier)).thenReturn(new EventServiceTicketTierResponse(
                otherTier, "Standard", BigDecimal.TEN, 10, Instant.now().plusSeconds(600),
                start.minusSeconds(30), otherEvent));
        mockMvc.perform(post("/api/v1/bookings").with(customer(90)).contentType(MediaType.APPLICATION_JSON)
                        .content(request(otherEvent, otherTier, 1, 90, key())))
                .andExpect(status().isConflict());
    }

    @Test
    void concurrentRequestsCannotOversellAndReadRoutesReturnSnapshots() throws Exception {
        int capacity = 3;
        long eventId = prepareCatalog(capacity);
        long tierId = eventId + 100_000;
        var executor = Executors.newFixedThreadPool(8);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Integer>> attempts = new java.util.ArrayList<>();
        for (int i = 0; i < 8; i++) {
            long customerId = 1000 + i;
            var identity = customer(customerId);
            attempts.add(executor.submit(() -> {
                start.await();
                return mockMvc.perform(post("/api/v1/bookings").with(identity).contentType(MediaType.APPLICATION_JSON)
                                .content(request(eventId, tierId, 1, customerId, key())))
                        .andReturn().getResponse().getStatus();
            }));
        }
        start.countDown();
        int created = 0;
        for (Future<Integer> attempt : attempts) {
            int status = attempt.get();
            assertThat(status).isIn(201, 409);
            if (status == 201) {
                created++;
            }
        }
        executor.shutdown();
        assertThat(created).isEqualTo(capacity);

        mockMvc.perform(get("/api/v1/bookings/customer/{customerId}", 1000).with(customer(1000))
                        .param("page", "0").param("size", "10"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/inventory/events/{eventId}", eventId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].reservedQuantity").value(3))
                .andExpect(jsonPath("$[0].availableQuantity").value(0));
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class ClockTestConfiguration {
        @Bean
        @Primary
        TestClock testClock() {
            return new TestClock();
        }
    }

    static class TestClock extends Clock {
        private final AtomicReference<Instant> now = new AtomicReference<>(Instant.now());

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return Clock.fixed(instant(), zone);
        }

        @Override
        public Instant instant() {
            return now.get();
        }
    }
}
