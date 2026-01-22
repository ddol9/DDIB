package com.a406.ddib.payment.domain.payment.exception;

import java.time.Instant;

public record PaymentErrorResponse(
	String timestamp,
	int statusCode,
	String errorCode,
	String message,
	String path
) {
	public static PaymentErrorResponse of(PaymentErrorCode errorCode, String path) {
		return new PaymentErrorResponse(
			Instant.now().toString(),
			errorCode.getStatus(),
			errorCode.getCode(),
			errorCode.getMessage(),
			path
		);
	}
}
