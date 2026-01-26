package com.a406.ddib.payment.domain.payment.exception;

import com.a406.ddib.payment.global.exception.ErrorCode;
import org.springframework.http.HttpStatus;

public enum PaymentErrorCode implements ErrorCode {
	INVALID_REQUEST("P2001", "잘못된 요청입니다.", HttpStatus.BAD_REQUEST),
	INVALID_AMOUNT("P2002", "금액이 일치하지 않습니다.", HttpStatus.BAD_REQUEST),
	TOKEN_MISMATCH("P2101", "토큰 정보와 요청이 일치하지 않습니다.", HttpStatus.UNAUTHORIZED),
	ORDER_NOT_FOUND("P2201", "orderId를 찾을 수 없습니다.", HttpStatus.NOT_FOUND),
	ORDER_NOT_CONFIRMABLE("P2301", "현재 상태에서 승인/취소가 불가능합니다.", HttpStatus.CONFLICT),
	ALREADY_CONFIRMED("P2302", "이미 승인 완료되었습니다.", HttpStatus.CONFLICT),
	PAYMENT_EXPIRED("P2401", "결제 시도가 만료되었습니다.", HttpStatus.GONE),
	TOKEN_EXPIRED("P2402", "토큰이 만료되었습니다.", HttpStatus.GONE),
	PG_ERROR("P2501", "PG 연동에 실패했습니다.", HttpStatus.BAD_GATEWAY),
	INTERNAL_SERVER_ERROR("P5000", "서버 내부 오류입니다.", HttpStatus.INTERNAL_SERVER_ERROR);

	private final String code;
	private final String message;
	private final HttpStatus status;

	PaymentErrorCode(String code, String message, HttpStatus status) {
		this.code = code;
		this.message = message;
		this.status = status;
	}

	@Override
	public String getCode() {
		return code;
	}

	@Override
	public String getMessage() {
		return message;
	}

	@Override
	public int getStatus() {
		return status.value();
	}
}
