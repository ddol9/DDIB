package com.a406.ddib.payment.domain.payment.event;

public enum PaymentInvalidatedReason {
	TOKEN_EXPIRED,
	TOKEN_MISMATCH,
	INVALID_AMOUNT
}
