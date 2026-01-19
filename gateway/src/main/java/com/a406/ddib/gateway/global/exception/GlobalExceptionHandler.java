package com.a406.ddib.gateway.global.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

	@ExceptionHandler(CustomException.class)
	public ResponseEntity<ErrorResponse> handleCustom(CustomException ex, HttpServletRequest request) {
		ErrorCode code = ex.getErrorCode();
		ErrorResponse body = ErrorResponse.of(code, request.getRequestURI());
		return ResponseEntity.status(code.getStatus()).body(body);
	}

	@ExceptionHandler({MethodArgumentNotValidException.class, BindException.class})
	public ResponseEntity<ErrorResponse> handleValidation(Exception ex, HttpServletRequest request) {
		String message = "잘못된 요청입니다.";
		if (ex instanceof MethodArgumentNotValidException manv && manv.getBindingResult().getFieldError() != null) {
			message = manv.getBindingResult().getFieldError().getDefaultMessage();
		} else if (ex instanceof BindException be && be.getFieldError() != null) {
			message = be.getFieldError().getDefaultMessage();
		}
		ErrorResponse body = ErrorResponse.of(CommonErrorCode.INVALID_REQUEST, message, request.getRequestURI());
		return ResponseEntity.status(CommonErrorCode.INVALID_REQUEST.getStatus()).body(body);
	}

	@ExceptionHandler(Exception.class)
	public ResponseEntity<ErrorResponse> handleUnhandled(Exception ex, HttpServletRequest request) {
		ErrorResponse body = ErrorResponse.of(CommonErrorCode.INTERNAL_SERVER_ERROR, request.getRequestURI());
		return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(body);
	}
}
