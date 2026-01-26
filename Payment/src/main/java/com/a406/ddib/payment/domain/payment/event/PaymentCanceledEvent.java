package com.a406.ddib.payment.domain.payment.event;

import com.a406.ddib.payment.domain.payment.entity.Payment;
import java.time.Instant;
import java.util.List;

public record PaymentCanceledEvent(
	String eventId,
	String eventType,
	Instant occurredAt,
	String traceId,
	String orderId,
	Long paymentId,
	Long userId,
	Long performanceId,
	Long optionId,
	List<String> seatIds,
	String reason
) {
	public static PaymentCanceledEvent from(
		Payment payment,
		String reason,
		String eventId,
		Instant occurredAt,
		String traceId
	) {
		return new PaymentCanceledEvent(
			eventId,
			"PAYMENT_CANCELED",
			occurredAt,
			traceId,
			payment.getOrderId(),
			payment.getId(),
			payment.getUserId(),
			payment.getPerformanceId(),
			payment.getOptionId(),
			payment.getSeatIds(),
			reason
		);
	}
}
