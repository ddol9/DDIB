package com.a406.ddib.gateway.global.exception;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.validation.BindException;
import org.springframework.web.bind.support.WebExchangeBindException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebExceptionHandler;
import reactor.core.publisher.Mono;
import reactor.core.Exceptions;

import java.nio.charset.StandardCharsets;

/**
 * WebFlux 전역 예외 처리기.
 * - 필터/라우팅 단계 포함 모든 예외를 표준 ErrorResponse로 변환
 */
@Component
@Order(-2) // 기본 ErrorWebExceptionHandler(-1)보다 우선 처리
@Slf4j
public class GlobalErrorWebExceptionHandler implements WebExceptionHandler {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    @Override
    public Mono<Void> handle(ServerWebExchange exchange, Throwable ex) {
        Throwable unwrapped = Exceptions.unwrap(ex);
        ServerHttpResponse response = exchange.getResponse();
        if (response.isCommitted()) {
            return Mono.error(unwrapped);
        }

        ErrorCode code;
        String message;

        CustomException custom = findCause(unwrapped, CustomException.class);
        if (custom != null) {
            code = custom.getErrorCode();
            message = custom.getMessage();
        } else if (findCause(unwrapped, WebExchangeBindException.class) != null
                || findCause(unwrapped, BindException.class) != null) {
            code = CommonErrorCode.INVALID_REQUEST;
            message = "잘못된 요청입니다.";
        } else {
            ResponseStatusException rse = findCause(unwrapped, ResponseStatusException.class);
            if (rse != null) {
                int status = rse.getStatusCode().value();
                code = mapStatusToErrorCode(status);
                message = rse.getReason() != null ? rse.getReason() : code.getMessage();
            } else {
                code = CommonErrorCode.INTERNAL_SERVER_ERROR;
                message = "서버 내부 오류";
            }
        }

        ErrorResponse body = ErrorResponse.of(code, message, exchange.getRequest().getPath().value());
        byte[] payload;
        try {
            payload = OBJECT_MAPPER.writeValueAsBytes(body);
        } catch (Exception e) {
            payload = ("{\"statusCode\":" + code.getStatus() + ",\"errorCode\":\"" + code.getCode() + "\"}")
                    .getBytes(StandardCharsets.UTF_8);
        }

        log.error("Unhandled exception at {} {} : {}", exchange.getRequest().getMethod(), exchange.getRequest().getPath(), unwrapped.getMessage(), unwrapped);

        response.setStatusCode(HttpStatus.valueOf(code.getStatus()));
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        return response.writeWith(Mono.just(response.bufferFactory().wrap(payload)));
    }

    private static <T extends Throwable> T findCause(Throwable ex, Class<T> type) {
        Throwable current = ex;
        int depth = 0;
        while (current != null && depth++ < 20) {
            if (type.isInstance(current)) {
                return type.cast(current);
            }
            current = current.getCause();
        }
        return null;
    }

    private static ErrorCode mapStatusToErrorCode(int status) {
        if (status == HttpStatus.NOT_FOUND.value()) {
            return CommonErrorCode.NOT_FOUND;
        }
        if (status == HttpStatus.BAD_REQUEST.value()) {
            return CommonErrorCode.INVALID_REQUEST;
        }
        if (status == HttpStatus.UNAUTHORIZED.value()) {
            return CommonErrorCode.UNAUTHORIZED;
        }
        if (status == HttpStatus.FORBIDDEN.value()) {
            return CommonErrorCode.FORBIDDEN;
        }
        return CommonErrorCode.INTERNAL_SERVER_ERROR;
    }
}
