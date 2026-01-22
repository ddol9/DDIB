package com.a406.ddib.payment.domain.payment.event;

import com.a406.ddib.payment.domain.payment.entity.Payment;
import java.time.Instant;
import java.util.List;

public record PaymentFailedEvent(
	String eventId,
	String eventType,
	Instant occurredAt,
	String traceId,
	String orderId,
	Long userId,
	Long performanceId,
	Long optionId,
	List<String> seatIds,
	int amount,
	String reason,
	String message
) {
	public static PaymentFailedEvent from(
		Payment payment,
		String reason,
		String eventId,
		Instant occurredAt,
		String traceId
	) {
		return new PaymentFailedEvent(
			eventId,
			"PAYMENT_FAILED",
			occurredAt,
			traceId,
			payment.getOrderId(),
			payment.getUserId(),
			payment.getPerformanceId(),
			payment.getOptionId(),
			payment.getSeatIds(),
			payment.getAmount(),
			reason,
			reason
		);
	}
}
