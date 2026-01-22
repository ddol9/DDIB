package com.a406.ddib.payment.domain.payment.dto;

import com.a406.ddib.payment.domain.payment.entity.Payment;
import java.time.Instant;

public record PaymentCancelResponse(
	Long paymentId,
	String orderId,
	String status,
	Instant canceledAt,
	boolean idempotent
) {
	public static PaymentCancelResponse from(Payment payment, boolean idempotent) {
		return new PaymentCancelResponse(
			payment.getId(),
			payment.getOrderId(),
			payment.getStatus().name(),
			payment.getCanceledAt(),
			idempotent
		);
	}
}
