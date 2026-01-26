package com.a406.ddib.payment.domain.payment.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class PaymentExpireScheduler {

	private final PaymentExpireService paymentExpireService;

	@Scheduled(fixedDelayString = "${payment.expire.fixed-delay-ms:2000}")
	public void expireReadyPayments() {
		int expired = paymentExpireService.expireReadyPayments();
		if (expired > 0) {
			log.info("READY 주문 만료 처리 완료: {}", expired);
		}
	}
}
