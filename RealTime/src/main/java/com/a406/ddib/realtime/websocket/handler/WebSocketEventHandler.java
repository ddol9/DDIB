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

        if (userId != null && performanceId != null && optionId != null) {
            seatLockService.releaseAllSeatsForUser(userId, performanceId, optionId);
        }

        roomManager.leaveRoom(sessionId);

        log.info("Session disconnected: sessionId={}, userId={}", sessionId, userId);
    }
}
