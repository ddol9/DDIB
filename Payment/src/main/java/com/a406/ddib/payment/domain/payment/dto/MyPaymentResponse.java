package com.a406.ddib.payment.domain.payment.dto;

import com.a406.ddib.payment.domain.payment.entity.Payment;
import java.time.Instant;
import java.util.List;

public record MyPaymentResponse(
	Long paymentId,
	String orderId,
	String status,
	int amount,
	Long performanceId,
	Long optionId,
	List<String> seatIds,
	Instant paidAt,
	Instant canceledAt
) {
	public static MyPaymentResponse from(Payment payment) {
		return new MyPaymentResponse(
			payment.getId(),
			payment.getOrderId(),
			payment.getStatus().name(),
			payment.getAmount(),
			payment.getPerformanceId(),
			payment.getOptionId(),
			payment.getSeatIds(),
			payment.getApprovedAt(),
			payment.getCanceledAt()
		);
	}
}
