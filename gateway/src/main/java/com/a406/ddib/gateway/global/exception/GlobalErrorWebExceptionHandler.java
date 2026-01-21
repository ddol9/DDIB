package com.a406.ddib.gateway.global.exception;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.validation.BindException;
import org.springframework.web.bind.support.WebExchangeBindException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;

/**
 * WebFlux 전역 예외 처리기.
 * - 필터/라우팅 단계 포함 모든 예외를 표준 ErrorResponse로 변환
 */
@Component
@Order(-2) // 기본 ErrorWebExceptionHandler(-1)보다 우선 처리
@Slf4j
public class GlobalErrorWebExceptionHandler implements org.springframework.web.server.WebExceptionHandler {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    @Override
    public Mono<Void> handle(ServerWebExchange exchange, Throwable ex) {
        ServerHttpResponse response = exchange.getResponse();
        if (response.isCommitted()) {
            return Mono.error(ex);
        }

        ErrorCode code;
        String message;

        if (ex instanceof CustomException ce) {
            code = ce.getErrorCode();
            message = ce.getMessage();
        } else if (ex instanceof WebExchangeBindException || ex instanceof BindException) {
            code = CommonErrorCode.INVALID_REQUEST;
            message = "잘못된 요청입니다.";
        } else if (ex instanceof ResponseStatusException rse) {
            code = CommonErrorCode.INTERNAL_SERVER_ERROR;
            message = rse.getReason() != null ? rse.getReason() : "서버 내부 오류";
        } else {
            code = CommonErrorCode.INTERNAL_SERVER_ERROR;
            message = "서버 내부 오류";
        }

        ErrorResponse body = ErrorResponse.of(code, message, exchange.getRequest().getPath().value());
        byte[] payload;
        try {
            payload = OBJECT_MAPPER.writeValueAsBytes(body);
        } catch (Exception e) {
            payload = ("{\"statusCode\":" + code.getStatus() + ",\"errorCode\":\"" + code.getCode() + "\"}")
                    .getBytes(StandardCharsets.UTF_8);
        }

        log.error("Unhandled exception at {} {} : {}", exchange.getRequest().getMethod(), exchange.getRequest().getPath(), ex.getMessage(), ex);

        response.setStatusCode(org.springframework.http.HttpStatus.valueOf(code.getStatus()));
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        return response.writeWith(Mono.just(response.bufferFactory().wrap(payload)));
    }
}
