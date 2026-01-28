package com.a406.ddib.realtime.domain.seat.controller;

import com.a406.ddib.realtime.domain.seat.dto.SeatLockResult;
import com.a406.ddib.realtime.domain.seat.dto.SeatReleaseResult;
import com.a406.ddib.realtime.domain.seat.dto.message.InitialStateMessage;
import com.a406.ddib.realtime.domain.seat.dto.request.SeatLockRequest;
import com.a406.ddib.realtime.domain.seat.dto.request.SeatReleaseRequest;
import com.a406.ddib.realtime.domain.seat.service.SeatEventService;
import com.a406.ddib.realtime.domain.seat.service.SeatLockService;
import com.a406.ddib.realtime.domain.seat.service.TokenValidationService;
import com.a406.ddib.realtime.websocket.interceptor.TokenAuthInterceptor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.simp.annotation.SendToUser;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.stereotype.Controller;

import java.util.Map;

@Slf4j
@Controller
@RequiredArgsConstructor
public class SeatWebSocketController {

    private final SeatLockService seatLockService;
    private final SeatEventService seatEventService;
    private final TokenValidationService tokenValidationService;

    @MessageMapping("/seats/lock")
    public void lockSeats(SeatLockRequest request, SimpMessageHeaderAccessor headerAccessor) {
        Map<String, Object> attributes = headerAccessor.getSessionAttributes();
        if (attributes == null) {
            log.warn("Lock request with no session attributes");
            return;
        }

        Long userId = (Long) attributes.get(TokenAuthInterceptor.ATTR_USER_ID);
        Long performanceId = (Long) attributes.get(TokenAuthInterceptor.ATTR_PERFORMANCE_ID);
        Long optionId = (Long) attributes.get(TokenAuthInterceptor.ATTR_OPTION_ID);

        if (!performanceId.equals(request.getPerformanceId()) || !optionId.equals(request.getOptionId())) {
            log.warn("Lock request mismatch: session({}, {}) vs request({}, {})",
                    performanceId, optionId, request.getPerformanceId(), request.getOptionId());
            return;
        }

        SeatLockResult result = seatLockService.lockSeats(userId, performanceId, optionId, request.getSeatIds());
        seatEventService.publishLockResult(userId, result);
    }

    @MessageMapping("/seats/release")
    public void releaseSeats(SeatReleaseRequest request, SimpMessageHeaderAccessor headerAccessor) {
        Map<String, Object> attributes = headerAccessor.getSessionAttributes();
        if (attributes == null) {
            log.warn("Release request with no session attributes");
            return;
        }

        Long userId = (Long) attributes.get(TokenAuthInterceptor.ATTR_USER_ID);
        Long performanceId = (Long) attributes.get(TokenAuthInterceptor.ATTR_PERFORMANCE_ID);
        Long optionId = (Long) attributes.get(TokenAuthInterceptor.ATTR_OPTION_ID);

        if (!performanceId.equals(request.getPerformanceId()) || !optionId.equals(request.getOptionId())) {
            log.warn("Release request mismatch: session({}, {}) vs request({}, {})",
                    performanceId, optionId, request.getPerformanceId(), request.getOptionId());
            return;
        }

        SeatReleaseResult result = seatLockService.releaseSeats(userId, performanceId, optionId, request.getSeatIds());
        seatEventService.publishReleaseResult(result);
    }

    @MessageMapping("/seats/init")
    @SendToUser("/queue/seats")
    public InitialStateMessage requestInitialState(SimpMessageHeaderAccessor headerAccessor) {
        Map<String, Object> attributes = headerAccessor.getSessionAttributes();
        if (attributes == null) {
            log.warn("Init request with no session attributes");
            return null;
        }

        Long userId = (Long) attributes.get(TokenAuthInterceptor.ATTR_USER_ID);
        Long performanceId = (Long) attributes.get(TokenAuthInterceptor.ATTR_PERFORMANCE_ID);
        Long optionId = (Long) attributes.get(TokenAuthInterceptor.ATTR_OPTION_ID);

        return seatLockService.getInitialState(userId, performanceId, optionId);
    }

    @MessageMapping("/token/invalidate")
    public void invalidateToken(SimpMessageHeaderAccessor headerAccessor) {
        Map<String, Object> attributes = headerAccessor.getSessionAttributes();
        if (attributes == null) {
            log.warn("Token invalidate request with no session attributes");
            return;
        }

        String tokenId = (String) attributes.get(TokenAuthInterceptor.ATTR_TOKEN_ID);
        Long performanceId = (Long) attributes.get(TokenAuthInterceptor.ATTR_PERFORMANCE_ID);
        Long optionId = (Long) attributes.get(TokenAuthInterceptor.ATTR_OPTION_ID);

        if (tokenId != null && performanceId != null && optionId != null) {
            tokenValidationService.invalidateToken(performanceId, optionId, tokenId);
        }
    }
}
