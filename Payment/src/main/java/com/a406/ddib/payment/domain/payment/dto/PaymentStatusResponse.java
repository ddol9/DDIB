package com.a406.ddib.payment.domain.payment.dto;

import com.a406.ddib.payment.domain.payment.entity.Payment;
import java.time.Instant;
import java.util.List;

public record PaymentStatusResponse(
	Long paymentId,
	String orderId,
	String status,
	int amount,
	Long performanceId,
	Long optionId,
	List<String> seatIds,
	Instant expiresAt,
	Instant lastUpdatedAt
) {
	public static PaymentStatusResponse from(Payment payment, Instant expiresAt) {
		return new PaymentStatusResponse(
			payment.getId(),
			payment.getOrderId(),
			payment.getStatus().name(),
			payment.getAmount(),
			payment.getPerformanceId(),
			payment.getOptionId(),
			payment.getSeatIds(),
			expiresAt,
			payment.getCreatedAt()
		);
	}
}
