package com.ticketflow.eventservice;

import org.junit.jupiter.api.Test;
import com.ticketflow.eventservice.PostgresSupport;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@ActiveProfiles("test")
@SpringBootTest(properties = "eureka.client.enabled=false")
class EventServiceApplicationTests extends PostgresSupport {

	@Test
	void contextLoads() {
	}

}
