package com.a406.ddib.payment.domain.payment.event;

import com.a406.ddib.payment.domain.payment.entity.Payment;
import java.time.Instant;
import java.util.List;

public record PaymentConfirmedEvent(
	Long paymentId,
	String paymentToken,
	Long userId,
	Long eventId,
	Long optionId,
	List<String> seatLabels,
	int amount,
	Instant paidAt
) {
	public static PaymentConfirmedEvent from(Payment payment) {
		return new PaymentConfirmedEvent(
			payment.getId(),
			payment.getPaymentToken(),
			payment.getUserId(),
			payment.getEventId(),
			payment.getOptionId(),
			payment.getSeatLabels(),
			payment.getAmount(),
			payment.getPaidAt()
		);
	}
}
