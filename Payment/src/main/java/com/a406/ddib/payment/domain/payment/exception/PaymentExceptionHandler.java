package com.a406.ddib.payment.domain.payment.exception;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Slf4j
@RestControllerAdvice
public class PaymentExceptionHandler {

	@ExceptionHandler(PaymentException.class)
	public ResponseEntity<PaymentErrorResponse> handlePaymentException(
		PaymentException exception,
		HttpServletRequest request
	) {
		PaymentErrorCode errorCode = exception.getErrorCode();
		log.warn("PaymentException: {} - {}", errorCode.getCode(), exception.getMessage());
		return ResponseEntity.status(errorCode.getStatus())
			.body(PaymentErrorResponse.of(errorCode, request.getRequestURI()));
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<PaymentErrorResponse> handleValidationException(
		MethodArgumentNotValidException exception,
		HttpServletRequest request
	) {
		log.warn("ValidationException: {}", exception.getMessage());
		return ResponseEntity.status(PaymentErrorCode.INVALID_REQUEST.getStatus())
			.body(PaymentErrorResponse.of(PaymentErrorCode.INVALID_REQUEST, request.getRequestURI()));
	}

	@ExceptionHandler(Exception.class)
	public ResponseEntity<PaymentErrorResponse> handleUnhandledException(
		Exception exception,
		HttpServletRequest request
	) {
		log.error("UnhandledException", exception);
		return ResponseEntity.status(PaymentErrorCode.INTERNAL_SERVER_ERROR.getStatus())
			.body(PaymentErrorResponse.of(PaymentErrorCode.INTERNAL_SERVER_ERROR, request.getRequestURI()));
	}
}
