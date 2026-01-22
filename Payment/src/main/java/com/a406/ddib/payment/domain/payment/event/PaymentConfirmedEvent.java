package com.a406.ddib.payment.domain.payment.event;

import com.a406.ddib.payment.domain.payment.entity.Payment;
import java.time.Instant;
import java.util.List;

public record PaymentConfirmedEvent(
	Long paymentId,
	String tokenId,
	Long userId,
	Long performanceId,
	Long optionId,
	List<String> seatIds,
	int amount,
	Instant approvedAt
) {
	public static PaymentConfirmedEvent from(Payment payment) {
		return new PaymentConfirmedEvent(
			payment.getId(),
			payment.getTokenId(),
			payment.getUserId(),
			payment.getPerformanceId(),
			payment.getOptionId(),
			payment.getSeatIds(),
			payment.getAmount(),
			payment.getApprovedAt()
		);
	}
}
