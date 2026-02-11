package com.a406.ddib.realtime.websocket.handler;

import com.a406.ddib.realtime.domain.seat.dto.SeatReleaseResult;
import com.a406.ddib.realtime.domain.seat.service.SeatEventService;
import com.a406.ddib.realtime.domain.seat.service.SeatLockService;
import com.a406.ddib.realtime.domain.seat.service.TokenValidationService;
import com.a406.ddib.realtime.websocket.interceptor.TokenAuthInterceptor;
import com.a406.ddib.realtime.websocket.room.RoomManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.SessionConnectedEvent;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;

import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class WebSocketEventHandler {

    private final RoomManager roomManager;
    private final SeatLockService seatLockService;
    private final SeatEventService seatEventService;
    private final TokenValidationService tokenValidationService;

    @EventListener
    public void handleSessionConnected(SessionConnectedEvent event) {
        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(event.getMessage());
        String sessionId = accessor.getSessionId();
        Map<String, Object> attributes = accessor.getSessionAttributes();

        if (attributes == null) {
            log.warn("Session connected but no attributes: {}", sessionId);
            return;
        }

        Long userId = (Long) attributes.get(TokenAuthInterceptor.ATTR_USER_ID);
        Long performanceId = (Long) attributes.get(TokenAuthInterceptor.ATTR_PERFORMANCE_ID);
        Long optionId = (Long) attributes.get(TokenAuthInterceptor.ATTR_OPTION_ID);
        if (userId == null || performanceId == null || optionId == null) {
            log.warn("Session connected but missing attributes: {}", sessionId);
            return;
        }

        roomManager.joinRoom(performanceId, optionId, sessionId, userId);

        log.info("Session connected: sessionId={}, userId={}, room={}:{}",
                sessionId, userId, performanceId, optionId);
    }

    /**
     * WebSocket 연결 종료 시 처리
     * - goingToPayment 플래그가 있으면 선점 유지 (결제 페이지 이동)
     * - 플래그가 없으면 선점 해제 (새로고침/뒤로가기)
     */
    @EventListener
    public void handleSessionDisconnect(SessionDisconnectEvent event) {
        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(event.getMessage());
        String sessionId = accessor.getSessionId();
        Map<String, Object> attributes = accessor.getSessionAttributes();

        if (attributes == null) {
            roomManager.leaveRoom(sessionId);
            return;
        }

        Long userId = (Long) attributes.get(TokenAuthInterceptor.ATTR_USER_ID);
        Long performanceId = (Long) attributes.get(TokenAuthInterceptor.ATTR_PERFORMANCE_ID);
        Long optionId = (Long) attributes.get(TokenAuthInterceptor.ATTR_OPTION_ID);
        String tokenId = (String) attributes.get(TokenAuthInterceptor.ATTR_TOKEN_ID);
        Boolean goingToPayment = (Boolean) attributes.get("goingToPayment");

        if (userId != null && performanceId != null && optionId != null) {
            boolean keepSeats = Boolean.TRUE.equals(goingToPayment);
            boolean redisFlag = seatLockService.checkAndClearGoingToPayment(userId, performanceId, optionId);
            log.info("Disconnect check: sessionFlag={}, redisFlag={}, userId={}", goingToPayment, redisFlag, userId);
            if (redisFlag) {
                keepSeats = true;
            }
            if (keepSeats) {
                // 결제 페이지로 이동 중 - 선점 유지
                log.info("Session disconnected - seats kept (going to payment): sessionId={}, userId={}",
                        sessionId, userId);
            } else {
                // 새로고침/뒤로가기 - 선점 해제
                if (tokenId != null) {
                    tokenValidationService.invalidateToken(performanceId, optionId, tokenId);
                    log.info("Session disconnected - token invalidated: sessionId={}, userId={}, tokenId={}",
                            sessionId, userId, tokenId);
                }
                SeatReleaseResult result = seatLockService.releaseAllSeatsForUser(userId, performanceId, optionId);
                if (result.hasReleasedSeats()) {
                    seatEventService.publishReleaseResult(result);
                    log.info("Session disconnected - released seats: sessionId={}, userId={}, seats={}",
                            sessionId, userId, result.getReleasedSeats());
                } else {
                    log.info("Session disconnected - no seats to release: sessionId={}, userId={}",
                            sessionId, userId);
                }
            }
        }

        roomManager.leaveRoom(sessionId);
    }
}
