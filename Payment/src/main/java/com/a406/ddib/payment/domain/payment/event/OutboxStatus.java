package com.a406.ddib.payment.domain.payment.event;

public enum OutboxStatus {
	PENDING,
	PROCESSING,
	SENT,
	FAILED
}
