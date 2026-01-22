package com.a406.ddib.payment.domain.payment.entity;

public enum PaymentStatus {
	READY,
	SUCCESS,
	INVALIDATED,
	EXPIRED,
	CANCELED,
	FAILED,
	CANCELED_BEFORE_APPROVAL
}
