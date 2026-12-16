package com.ticketflow.booking_service;

import com.ticketflow.booking_service.config.TestMockConfig;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
@Import(TestMockConfig.class)
class BookingServiceApplicationTests {

    @Test
    void contextLoads() {
    }
}
