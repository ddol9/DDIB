package com.a406.ddib.payment.domain.outbox;

public enum OutboxStatus {
	PENDING,
	PROCESSING,
	SENT,
	FAILED
}
