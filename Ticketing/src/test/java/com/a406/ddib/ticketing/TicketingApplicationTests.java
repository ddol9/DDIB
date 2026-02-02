package com.a406.ddib.ticketing;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = "outbox.enabled=false")
class TicketingApplicationTests {

	@Test
	void contextLoads() {
	}

}
