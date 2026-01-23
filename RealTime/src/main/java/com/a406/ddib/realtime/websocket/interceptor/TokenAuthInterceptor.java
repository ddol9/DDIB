package com.a406.ddib.realtime.websocket.interceptor;

import com.a406.ddib.realtime.domain.seat.dto.TokenInfo;
import com.a406.ddib.realtime.domain.seat.service.TokenValidationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;

import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class TokenAuthInterceptor implements HandshakeInterceptor {

    private final TokenValidationService tokenValidationService;

    public static final String ATTR_USER_ID = "userId";
    public static final String ATTR_PERFORMANCE_ID = "performanceId";
    public static final String ATTR_OPTION_ID = "optionId";
    public static final String ATTR_TOKEN_ID = "tokenId";

    @Override
    public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response,
                                   WebSocketHandler wsHandler, Map<String, Object> attributes) {
        try {
            String tokenId = extractTokenFromRequest(request);

            // TODO: 개발 테스트용 - 토큰 없으면 쿼리 파라미터 또는 기본값 사용
            if (tokenId == null) {
                Long userId = extractLongParam(request, "userId", 1L);
                Long performanceId = extractLongParam(request, "performanceId", 1L);
                Long optionId = extractLongParam(request, "optionId", 1L);

                log.warn("WebSocket handshake: No token provided, using test mode - userId={}, performanceId={}, optionId={}",
                        userId, performanceId, optionId);

                attributes.put(ATTR_USER_ID, userId);
                attributes.put(ATTR_PERFORMANCE_ID, performanceId);
                attributes.put(ATTR_OPTION_ID, optionId);
                attributes.put(ATTR_TOKEN_ID, "test-token-" + userId);
                return true;
            }

            TokenInfo tokenInfo = tokenValidationService.validateToken(tokenId);

            attributes.put(ATTR_USER_ID, tokenInfo.getUserId());
            attributes.put(ATTR_PERFORMANCE_ID, tokenInfo.getPerformanceId());
            attributes.put(ATTR_OPTION_ID, tokenInfo.getOptionId());
            attributes.put(ATTR_TOKEN_ID, tokenId);

            log.info("WebSocket handshake success: userId={}, performanceId={}, optionId={}",
                    tokenInfo.getUserId(), tokenInfo.getPerformanceId(), tokenInfo.getOptionId());

            return true;
        } catch (Exception e) {
            log.warn("WebSocket handshake failed: {}", e.getMessage());
            return false;
        }
    }

    @Override
    public void afterHandshake(ServerHttpRequest request, ServerHttpResponse response,
                               WebSocketHandler wsHandler, Exception exception) {
        if (exception != null) {
            log.error("WebSocket handshake error", exception);
        }
    }

    private String extractTokenFromRequest(ServerHttpRequest request) {
        if (request instanceof ServletServerHttpRequest servletRequest) {
            String token = servletRequest.getServletRequest().getParameter("token");
            if (token != null) {
                return token;
            }
        }

        String query = request.getURI().getQuery();
        if (query != null) {
            for (String param : query.split("&")) {
                String[] pair = param.split("=");
                if (pair.length == 2 && "token".equals(pair[0])) {
                    return pair[1];
                }
            }
        }

        return null;
    }

    private Long extractLongParam(ServerHttpRequest request, String paramName, Long defaultValue) {
        if (request instanceof ServletServerHttpRequest servletRequest) {
            String value = servletRequest.getServletRequest().getParameter(paramName);
            if (value != null) {
                try {
                    return Long.parseLong(value);
                } catch (NumberFormatException e) {
                    return defaultValue;
                }
            }
        }

        String query = request.getURI().getQuery();
        if (query != null) {
            for (String param : query.split("&")) {
                String[] pair = param.split("=");
                if (pair.length == 2 && paramName.equals(pair[0])) {
                    try {
                        return Long.parseLong(pair[1]);
                    } catch (NumberFormatException e) {
                        return defaultValue;
                    }
                }
            }
        }

        return defaultValue;
    }
}
