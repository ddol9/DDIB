package com.a406.ddib.payment;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@SpringBootTest
@Import(PaymentTestConfig.class)
class PaymentApplicationTests {

	@Test
	void should_loadContext() {
	}

}
