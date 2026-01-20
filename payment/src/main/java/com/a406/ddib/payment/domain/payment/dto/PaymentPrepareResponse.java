package com.a406.ddib.payment.domain.payment.dto;

public record PaymentPrepareResponse(
	Long paymentId,
	String orderId,
	String status
) {
}
