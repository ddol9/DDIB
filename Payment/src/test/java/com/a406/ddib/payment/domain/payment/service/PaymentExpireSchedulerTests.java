package com.a406.ddib.payment.domain.payment.service;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PaymentExpireSchedulerTests {

	@Mock
	private PaymentExpireService paymentExpireService;

	private PaymentExpireScheduler paymentExpireScheduler;

	@BeforeEach
	void setUp() {
		paymentExpireScheduler = new PaymentExpireScheduler(paymentExpireService);
	}

	@Test
	void should_invokeExpireService() {
		when(paymentExpireService.expireReadyPayments()).thenReturn(1);

		paymentExpireScheduler.expireReadyPayments();

		verify(paymentExpireService).expireReadyPayments();
	}
}
