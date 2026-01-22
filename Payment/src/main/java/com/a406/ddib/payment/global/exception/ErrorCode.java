package com.a406.ddib.payment.global.exception;

public interface ErrorCode {
	String getCode();
	String getMessage();
	int getStatus();
}
