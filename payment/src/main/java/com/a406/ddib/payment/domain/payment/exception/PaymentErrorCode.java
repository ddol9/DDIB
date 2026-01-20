package com.a406.ddib.payment.domain.payment.exception;

import org.springframework.http.HttpStatus;

public enum PaymentErrorCode {
	INVALID_REQUEST("P4000", "잘못된 요청입니다.", HttpStatus.BAD_REQUEST),
	INVALID_AMOUNT("P4001", "결제 금액이 올바르지 않습니다.", HttpStatus.BAD_REQUEST),
	LOCK_EXPIRED("P4002", "좌석 HOLD가 만료되었습니다.", HttpStatus.CONFLICT),
	DUPLICATE_PAYMENT_TOKEN("P4003", "이미 결제 준비가 존재합니다.", HttpStatus.CONFLICT),
	PAYMENT_ALREADY_PROCESSED("P4004", "이미 처리된 결제입니다.", HttpStatus.CONFLICT),
	INTERNAL_SERVER_ERROR("P5000", "서버 내부 오류입니다.", HttpStatus.INTERNAL_SERVER_ERROR);

	private final String code;
	private final String message;
	private final HttpStatus status;

	PaymentErrorCode(String code, String message, HttpStatus status) {
		this.code = code;
		this.message = message;
		this.status = status;
	}

	public String getCode() {
		return code;
	}

	public String getMessage() {
		return message;
	}

	public HttpStatus getStatus() {
		return status;
	}
}
