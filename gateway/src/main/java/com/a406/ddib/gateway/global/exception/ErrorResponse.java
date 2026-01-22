package com.a406.ddib.gateway.global.exception;

import java.time.OffsetDateTime;

public record ErrorResponse(
		OffsetDateTime timestamp,
		int statusCode,
		String errorCode,
		String message,
		String path
) {
	public static ErrorResponse of(ErrorCode code, String path) {
		return new ErrorResponse(
				OffsetDateTime.now(),
				code.getStatus(),
				code.getCode(),
				code.getMessage(),
				path
		);
	}

	public static ErrorResponse of(ErrorCode code, String message, String path) {
		return new ErrorResponse(
				OffsetDateTime.now(),
				code.getStatus(),
				code.getCode(),
				message,
				path
		);
	}
}
