package com.a406.ddib.payment.domain.payment.dto;

import com.a406.ddib.payment.domain.payment.entity.Payment;
import java.time.Instant;

public record PaymentConfirmResponse(
	Long paymentId,
	String status,
	Instant paidAt,
	String method
) {
	public static PaymentConfirmResponse from(Payment payment) {
		return new PaymentConfirmResponse(
			payment.getId(),
			payment.getStatus().name(),
			payment.getPaidAt(),
			payment.getMethod()
		);
	}
}
