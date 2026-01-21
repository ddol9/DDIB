package com.a406.ddib.gateway.global.filter;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.annotation.Order;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * 모든 요청에 Trace Id 헤더를 보장한다.
 */
@Component
@Order(-100) // Jwt 필터보다 먼저 실행
public class TraceIdFilter implements GlobalFilter {

    private static final String HDR_TRACE_ID = "X-Trace-Id";

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String traceId = exchange.getRequest().getHeaders().getFirst(HDR_TRACE_ID);
        if (!StringUtils.hasText(traceId)) {
            traceId = UUID.randomUUID().toString();
        }
        final String finalTraceId = traceId;

        ServerHttpRequest mutated = exchange.getRequest().mutate()
                .headers(headers -> headers.set(HDR_TRACE_ID, finalTraceId))
                .build();

        exchange.getResponse().getHeaders().set(HDR_TRACE_ID, finalTraceId);

        return chain.filter(exchange.mutate().request(mutated).build());
    }
}
