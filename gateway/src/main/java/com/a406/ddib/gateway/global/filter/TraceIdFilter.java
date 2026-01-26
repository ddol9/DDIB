package com.a406.ddib.gateway.global.filter;

import org.slf4j.MDC;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.annotation.Order;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;
import reactor.util.context.Context;

import java.util.UUID;

@Component
@Order(-100)
public class TraceIdFilter implements GlobalFilter {

    public static final String TRACE_ID = "traceId";
    public static final String HDR_TRACE_ID = "X-Trace-Id";

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {

        String traceId = exchange.getRequest()
                .getHeaders()
                .getFirst(HDR_TRACE_ID);

        if (!StringUtils.hasText(traceId)) {
            traceId = UUID.randomUUID().toString();
        }

        ServerHttpRequest mutatedRequest = exchange.getRequest().mutate()
                .header(HDR_TRACE_ID, traceId)
                .build();

        exchange.getResponse().getHeaders()
                .set(HDR_TRACE_ID, traceId);

        String finalTraceId = traceId;
        return chain.filter(exchange.mutate().request(mutatedRequest).build())
                // Reactor Context에 traceId 저장
                .contextWrite(Context.of(TRACE_ID, traceId))
                // 로그 출력 시 MDC 세팅
                .doOnEach(signal -> {
                    if (signal.isOnNext() || signal.isOnComplete()) {
                        MDC.put(TRACE_ID, finalTraceId);
                    }
                })
                .doFinally(signal -> MDC.clear());
    }
}
