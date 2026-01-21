package com.a406.ddib.payment.domain.payment.pg;

import java.time.Instant;

public record PgCancelResult(
	boolean success,
	Instant canceledAt,
	String errorMessage
) {
	public static PgCancelResult success(Instant canceledAt) {
		return new PgCancelResult(true, canceledAt, null);
	}

	public static PgCancelResult failure(String errorMessage) {
		return new PgCancelResult(false, null, errorMessage);
	}
}
