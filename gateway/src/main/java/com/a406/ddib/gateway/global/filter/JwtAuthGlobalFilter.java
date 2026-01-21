package com.a406.ddib.gateway.global.filter;

import com.a406.ddib.gateway.global.exception.CommonErrorCode;
import com.a406.ddib.gateway.global.exception.ErrorCode;
import com.a406.ddib.gateway.global.exception.ErrorResponse;
import com.a406.ddib.gateway.global.jwt.JwtPayload;
import com.a406.ddib.gateway.global.jwt.JwtTokenProvider;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;

/**
 * WebFlux 기반 Gateway GlobalFilter:
 * - Authorization 헤더에서 Bearer 토큰 추출 및 검증
 * - 페이로드를 표준 헤더(X-User-Id, X-Username, X-User-Role)로 주입
 * - Authorization 헤더는 다운스트림으로 전달하지 않음
 * - 화이트리스트 경로는 필터링 없이 통과
 */
@Component
@Order(-50) // TraceIdFilter보다 뒤에서 실행
@RequiredArgsConstructor
public class JwtAuthGlobalFilter implements GlobalFilter {

    private static final String HDR_USER_ID = "X-User-Id";
    private static final String HDR_USERNAME = "X-Username";
    private static final String HDR_USER_ROLE = "X-User-Role";
    private static final List<String> WHITELIST_PATTERNS = List.of(
            "/api/auth/**",
            "/actuator/**"
    );
    private static final AntPathMatcher PATH_MATCHER = new AntPathMatcher();
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private final JwtTokenProvider tokenProvider;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String path = exchange.getRequest().getPath().value();
        if (isWhitelisted(path)) {
            return chain.filter(exchange);
        }

        String token = tokenProvider.resolveFromAuthorization(
                exchange.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION));
        if (!StringUtils.hasText(token)) {
            return unauthorized(exchange, CommonErrorCode.UNAUTHORIZED, "인증 토큰이 필요합니다.", path);
        }

        if (!tokenProvider.validate(token)) {
            return unauthorized(exchange, CommonErrorCode.UNAUTHORIZED, "유효하지 않은 토큰입니다.", path);
        }

        JwtPayload payload = tokenProvider.parse(token);
        if (payload == null) {
            return unauthorized(exchange, CommonErrorCode.UNAUTHORIZED, "토큰을 파싱할 수 없습니다.", path);
        }

        ServerHttpRequest mutatedRequest = exchange.getRequest().mutate()
                .headers(headers -> {
                    headers.remove(HttpHeaders.AUTHORIZATION);
                    setIfNotNull(headers, HDR_USER_ID, payload.userId());
                    setIfNotNull(headers, HDR_USERNAME, payload.name());
                    setIfNotNull(headers, HDR_USER_ROLE, payload.role());
                })
                .build();

        return chain.filter(exchange.mutate().request(mutatedRequest).build());
    }

    private boolean isWhitelisted(String path) {
        return WHITELIST_PATTERNS.stream().anyMatch(pattern -> PATH_MATCHER.match(pattern, path));
    }

    private Mono<Void> unauthorized(ServerWebExchange exchange, ErrorCode code, String message, String path) {
        ErrorResponse body = ErrorResponse.of(code, message, path);
        byte[] payload;
        try {
            payload = OBJECT_MAPPER.writeValueAsBytes(body);
        } catch (Exception ex) {
            payload = ("{\"statusCode\":401,\"errorCode\":\"" + code.getCode() + "\"}").getBytes(StandardCharsets.UTF_8);
        }

        exchange.getResponse().setStatusCode(HttpStatus.valueOf(code.getStatus()));
        exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_JSON);
        return exchange.getResponse()
                .writeWith(Mono.just(exchange.getResponse().bufferFactory().wrap(payload)));
    }

    private static void setIfNotNull(HttpHeaders headers, String key, Object value) {
        if (Objects.nonNull(value)) {
            headers.set(key, String.valueOf(value));
        }
    }
}
