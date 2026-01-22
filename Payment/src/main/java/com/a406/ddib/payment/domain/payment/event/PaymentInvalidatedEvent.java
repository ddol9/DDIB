package com.a406.ddib.payment.domain.payment.event;

import com.a406.ddib.payment.domain.payment.entity.Payment;
import java.time.Instant;
import java.util.List;

public record PaymentInvalidatedEvent(
	String eventId,
	String eventType,
	Instant occurredAt,
	String traceId,
	String orderId,
	Long userId,
	String tokenId,
	Long performanceId,
	Long optionId,
	List<String> seatIds,
	String reason
) {
	public static PaymentInvalidatedEvent from(
		Payment payment,
		PaymentInvalidatedReason reason,
		String eventId,
		Instant occurredAt,
		String traceId
	) {
		return new PaymentInvalidatedEvent(
			eventId,
			"PAYMENT_INVALIDATED",
			occurredAt,
			traceId,
			payment.getOrderId(),
			payment.getUserId(),
			payment.getTokenId(),
			payment.getPerformanceId(),
			payment.getOptionId(),
			payment.getSeatIds(),
			reason.name()
		);
	}
}
