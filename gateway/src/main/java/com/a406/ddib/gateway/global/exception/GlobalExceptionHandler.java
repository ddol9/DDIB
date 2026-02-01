package com.a406.ddib.gateway.global.exception;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.reactive.resource.NoResourceFoundException;
import org.springframework.web.server.ServerWebExchange;

@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

	@ExceptionHandler(CustomException.class)
	public ResponseEntity<ErrorResponse> handleCustom(CustomException ex, ServerWebExchange exchange) {
		ErrorCode code = ex.getErrorCode();
		ErrorResponse body = ErrorResponse.of(code, exchange.getRequest().getPath().value());
		return ResponseEntity.status(code.getStatus()).body(body);
	}

	@ExceptionHandler({MethodArgumentNotValidException.class, BindException.class})
	public ResponseEntity<ErrorResponse> handleValidation(Exception ex, ServerWebExchange exchange) {
		String message = "잘못된 요청입니다.";
		if (ex instanceof MethodArgumentNotValidException manv && manv.getBindingResult().getFieldError() != null) {
			message = manv.getBindingResult().getFieldError().getDefaultMessage();
		} else if (ex instanceof BindException be && be.getFieldError() != null) {
			message = be.getFieldError().getDefaultMessage();
		}
		ErrorResponse body = ErrorResponse.of(CommonErrorCode.INVALID_REQUEST, message, exchange.getRequest().getPath().value());
		return ResponseEntity.status(CommonErrorCode.INVALID_REQUEST.getStatus()).body(body);
	}

	@ExceptionHandler(NoResourceFoundException.class)
	public ResponseEntity<ErrorResponse> handleNotFound(NoResourceFoundException ex, ServerWebExchange exchange) {
		ErrorResponse body = ErrorResponse.of(CommonErrorCode.NOT_FOUND, exchange.getRequest().getPath().value());
		return ResponseEntity.status(HttpStatus.NOT_FOUND).body(body);
	}

	@ExceptionHandler(Exception.class)
	public ResponseEntity<ErrorResponse> handleUnhandled(Exception ex, ServerWebExchange exchange) {
		log.error("Unhandled exception at {} {}", exchange.getRequest().getMethod(), exchange.getRequest().getPath().value(), ex);
		ErrorResponse body = ErrorResponse.of(CommonErrorCode.INTERNAL_SERVER_ERROR, exchange.getRequest().getPath().value());
		return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(body);
	}
}
