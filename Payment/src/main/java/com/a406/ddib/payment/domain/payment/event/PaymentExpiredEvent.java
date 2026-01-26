package com.a406.ddib.payment.domain.payment.event;

import com.a406.ddib.payment.domain.payment.entity.Payment;
import java.time.Instant;
import java.util.List;

public record PaymentExpiredEvent(
	String eventId,
	String eventType,
	Instant occurredAt,
	String traceId,
	String orderId,
	Long userId,
	Long performanceId,
	Long optionId,
	List<String> seatIds
) {
	public static PaymentExpiredEvent from(Payment payment, String eventId, Instant occurredAt, String traceId) {
		return new PaymentExpiredEvent(
			eventId,
			"PAYMENT_EXPIRED",
			occurredAt,
			traceId,
			payment.getOrderId(),
			payment.getUserId(),
			payment.getPerformanceId(),
			payment.getOptionId(),
			payment.getSeatIds()
		);
	}
}
