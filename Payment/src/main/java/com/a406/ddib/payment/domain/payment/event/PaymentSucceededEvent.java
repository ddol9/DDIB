package com.a406.ddib.payment.domain.payment.event;

import com.a406.ddib.payment.domain.payment.entity.Payment;
import java.time.Instant;
import java.util.List;

public record PaymentSucceededEvent(
	String eventId,
	String eventType,
	Instant occurredAt,
	String traceId,
	String orderId,
	Long paymentId,
	String paymentKey,
	Long userId,
	String tokenId,
	Long performanceId,
	Long optionId,
	List<String> seatIds,
	int amount,
	String method
) {
	public static PaymentSucceededEvent from(Payment payment, String eventId, Instant occurredAt, String traceId) {
		return new PaymentSucceededEvent(
			eventId,
			"PAYMENT_SUCCEEDED",
			occurredAt,
			traceId,
			payment.getOrderId(),
			payment.getId(),
			payment.getPaymentKey(),
			payment.getUserId(),
			payment.getTokenId(),
			payment.getPerformanceId(),
			payment.getOptionId(),
			payment.getSeatIds(),
			payment.getAmount(),
			payment.getMethod()
		);
	}
}
