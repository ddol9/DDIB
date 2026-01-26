package com.a406.ddib.realtime.websocket.handler;

import com.a406.ddib.realtime.domain.seat.dto.message.InitialStateMessage;
import com.a406.ddib.realtime.domain.seat.service.BroadcastService;
import com.a406.ddib.realtime.domain.seat.service.SeatLockService;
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
    private final BroadcastService broadcastService;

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

        InitialStateMessage initialState = seatLockService.getInitialState(performanceId, optionId);
        broadcastService.sendToUser(userId, initialState);

        log.info("Session connected: sessionId={}, userId={}, room={}:{}",
                sessionId, userId, performanceId, optionId);
    }

    /**
     * WebSocket 연결 종료 시 처리
     *
     * 좌석 Lock은 즉시 해제하지 않고 TTL에 맡김
     * - 결제 페이지 이동 시: 연결 끊어지지만 Lock 유지 (TTL까지)
     * - 새로고침/창 닫기: Lock은 TTL 만료 시 자동 해제
     * - 명시적 해제: /app/seats/release 메시지로 처리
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

        // disconnect 시 좌석 즉시 해제하지 않음 (TTL에 맡김)
        // 결제 페이지 이동 등을 고려하여 Lock은 TTL까지 유지

        roomManager.leaveRoom(sessionId);

        log.info("Session disconnected: sessionId={}, userId={} (seats remain locked until TTL)",
                 sessionId, userId);
    }
}
