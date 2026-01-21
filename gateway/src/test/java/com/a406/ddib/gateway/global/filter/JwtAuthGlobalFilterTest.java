package com.a406.ddib.gateway.global.filter;

import com.a406.ddib.gateway.global.jwt.JwtProperties;
import com.a406.ddib.gateway.global.jwt.JwtTokenProviderImpl;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtAuthGlobalFilterTest {

    private JwtAuthGlobalFilter jwtFilter;
    private TraceIdFilter traceIdFilter;
    private String secret;

    @BeforeEach
    void setup() {
        secret = "test-secret-key-for-jwt-authentication-1234567890";
        JwtProperties props = new JwtProperties();
        props.setSecret(secret);
        props.setAccessTokenValiditySeconds(3600);
        props.setRefreshTokenValiditySeconds(1209600);
        jwtFilter = new JwtAuthGlobalFilter(new JwtTokenProviderImpl(props));
        traceIdFilter = new TraceIdFilter();
    }

    @Test
    @DisplayName("Bearer 토큰이 있으면 사용자 헤더와 Trace-Id를 주입하고 Authorization은 제거한다")
    void shouldInjectHeaders_whenValidTokenProvided() {
        MockServerHttpRequest request = MockServerHttpRequest.get("/ping")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + createToken("USER"))
                .accept(MediaType.APPLICATION_JSON)
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);
        CapturingChain chain = new CapturingChain();

        traceIdFilter.filter(exchange, ex1 -> jwtFilter.filter(ex1, chain)).block();

        ServerHttpRequest forwarded = chain.captured.get();
        assertThat(forwarded).as("체인까지 전달된 요청").isNotNull();
        HttpHeaders headers = forwarded.getHeaders();
        assertThat(headers.getFirst("X-User-Id")).isEqualTo("1");
        assertThat(headers.getFirst("X-Username")).isEqualTo("dummy");
        assertThat(headers.getFirst("X-User-Role")).isEqualTo("USER");
        assertThat(headers.getFirst("X-Trace-Id")).isNotBlank();
        assertThat(headers.getFirst(HttpHeaders.AUTHORIZATION)).isNull();
    }

    @Test
    @DisplayName("Authorization 헤더가 없으면 401 반환")
    void shouldReturnUnauthorized_whenNoAuthorization() {
        MockServerHttpRequest request = MockServerHttpRequest.get("/ping").build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);
        CapturingChain chain = new CapturingChain();

        assertThatThrownBy(() -> jwtFilter.filter(exchange, chain).block())
                .isInstanceOf(RuntimeException.class);
        assertThat(chain.captured.get()).isNull();
    }

    @Test
    @DisplayName("화이트리스트 경로는 JWT 필터를 건너뛰고 Trace-Id만 추가한다")
    void shouldSkipWhitelist() {
        MockServerHttpRequest request = MockServerHttpRequest.get("/api/auth/login")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + createToken("USER"))
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);
        CapturingChain chain = new CapturingChain();

        traceIdFilter.filter(exchange, ex1 -> jwtFilter.filter(ex1, chain)).block();

        ServerHttpRequest forwarded = chain.captured.get();
        assertThat(forwarded).isNotNull();
        HttpHeaders headers = forwarded.getHeaders();
        assertThat(headers.getFirst("X-User-Id")).isNull();
        assertThat(headers.getFirst("X-Username")).isNull();
        assertThat(headers.getFirst("X-User-Role")).isNull();
        assertThat(headers.getFirst("X-Trace-Id")).isNotBlank();
    }

    private String createToken(String role) {
        return Jwts.builder()
                .claim("userId", 1)
                .claim("username", "dummy")
                .claim("role", role)
                .claim("tokenType", "ACCESS")
                .id("test-id")
                .signWith(Keys.hmacShaKeyFor(secret.getBytes()))
                .compact();
    }

    private static class CapturingChain implements GatewayFilterChain {
        private final AtomicReference<ServerHttpRequest> captured = new AtomicReference<>();

        @Override
        public Mono<Void> filter(org.springframework.web.server.ServerWebExchange exchange) {
            captured.set(exchange.getRequest());
            return Mono.empty();
        }
    }
}
