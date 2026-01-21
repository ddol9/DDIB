package com.a406.ddib.payment.domain.payment.dto;

import com.a406.ddib.payment.domain.payment.entity.Payment;
import java.time.Instant;

public record PaymentCancelResponse(
	Long paymentId,
	String status,
	Instant canceledAt,
	Integer cancelAmount,
	String cancelReason
) {
	public static PaymentCancelResponse from(Payment payment) {
		return new PaymentCancelResponse(
			payment.getId(),
			payment.getStatus().name(),
			payment.getCanceledAt(),
			payment.getCancelAmount(),
			payment.getCancelReason()
		);
	}
}
