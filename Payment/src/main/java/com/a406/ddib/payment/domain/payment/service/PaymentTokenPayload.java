package com.a406.ddib.payment.domain.payment.service;

import java.util.List;

public record PaymentTokenPayload(
	Long userId,
	Long performanceId,
	Long optionId,
	List<String> seatIds,
	Integer amount
) {
}
