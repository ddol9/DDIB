package com.a406.ddib.gateway.global.filter;

import com.a406.ddib.gateway.global.exception.CommonErrorCode;
import com.a406.ddib.gateway.global.exception.CustomException;
import com.a406.ddib.gateway.global.jwt.JwtPayload;
import com.a406.ddib.gateway.global.jwt.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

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
            // ===== Auth / Public API =====
            "/api/auth/**",

            // ===== Swagger (Gateway) =====
            "/swagger-ui.html",
            "/swagger-ui/**",
            "/v3/api-docs/**",
            "/favicon.ico",

            // ===== Ticket 조회 =====
            "/api/ticketing/performances/**",
            "/api/ticketing/performances",

            // ===== Test =====
            "/api/ticketing/test/**",
            "/api/auth/test/**",

            // ===== Swagger (각 마이크로서비스) =====
            "/api/auth/v3/api-docs",
            "/api/users/v3/api-docs",
            "/api/payments/v3/api-docs",
            "/api/swap/v3/api-docs",
            "/api/queue/v3/api-docs",
            "/api/ticketing/v3/api-docs",
            "/api/reservations/v3/api-docs",
            "/api/realtime/v3/api-docs",

            // ===== Actuator =====
            "/actuator/**",
            // ===== Test Page =====
            "/test-seats.html",
            "/test-seats-dev.html",
            "/test-seats-token.html",
            // == must be deleted
            "/ws/**"
    );
    private static final AntPathMatcher PATH_MATCHER = new AntPathMatcher();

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
            return Mono.error(new CustomException(CommonErrorCode.UNAUTHORIZED));
        }

        if (!tokenProvider.validate(token)) {
            return Mono.error(new CustomException(CommonErrorCode.UNAUTHORIZED));
        }

        JwtPayload payload = tokenProvider.parse(token);
        if (payload == null) {
            return Mono.error(new CustomException(CommonErrorCode.UNAUTHORIZED));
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

    private static void setIfNotNull(HttpHeaders headers, String key, Object value) {
        if (Objects.nonNull(value)) {
            headers.set(key, String.valueOf(value));
        }
    }
}
