package com.a406.ddib.realtime.domain.seat.service;

import com.a406.ddib.realtime.domain.seat.dto.SeatLockResult;
import com.a406.ddib.realtime.domain.seat.dto.SeatReleaseResult;
import com.a406.ddib.realtime.domain.seat.dto.event.SeatBroadcastEvent;
import com.a406.ddib.realtime.domain.seat.dto.message.SeatLockedMessage;
import com.a406.ddib.realtime.domain.seat.dto.message.SeatReleasedMessage;
import com.a406.ddib.realtime.domain.seat.dto.response.LockFailedResponse;
import com.a406.ddib.realtime.domain.seat.dto.response.LockSuccessResponse;
import com.a406.ddib.realtime.domain.seat.event.RedisEventPublisher;
import com.a406.ddib.realtime.domain.seat.repository.SeatStore;
import com.a406.ddib.realtime.global.util.TimeUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 좌석 이벤트 발행 서비스
 * Lock/Release 결과를 받아 WebSocket 및 Redis Pub/Sub으로 브로드캐스트
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SeatEventService {

    private final BroadcastService broadcastService;
    private final RedisEventPublisher redisEventPublisher;
    private final SeatStore seatStore;

    public void publishLockResult(Long userId, SeatLockResult result) {
        String timestamp = TimeUtils.nowIsoString();

        if (result.hasLockedSeats()) {
            LockSuccessResponse successResponse = LockSuccessResponse.of(
                    result.getPerformanceId(),
                    result.getOptionId(),
                    result.getLockedSeats(),
                    result.getExpiresAt(),
                    timestamp
            );
            broadcastService.sendToUser(userId, successResponse);

            SeatLockedMessage broadcastMessage = SeatLockedMessage.of(
                    result.getPerformanceId(),
                    result.getOptionId(),
                    result.getLockedSeats(),
                    timestamp
            );
            redisEventPublisher.publishToRoom(
                    SeatBroadcastEvent.EventType.SEAT_LOCKED,
                    result.getPerformanceId(),
                    result.getOptionId(),
                    broadcastMessage
            );
        }

        if (result.hasFailedSeats()) {
            String reason = determineFailureReason(
                    result.getPerformanceId(),
                    result.getOptionId(),
                    result.getFailedSeats()
            );
            LockFailedResponse failedResponse = LockFailedResponse.of(
                    result.getPerformanceId(),
                    result.getOptionId(),
                    result.getFailedSeats(),
                    reason,
                    timestamp
            );
            broadcastService.sendToUser(userId, failedResponse);
        }
    }

    public void publishReleaseResult(SeatReleaseResult result) {
        if (result.hasReleasedSeats()) {
            String timestamp = TimeUtils.nowIsoString();
            SeatReleasedMessage message = SeatReleasedMessage.of(
                    result.getPerformanceId(),
                    result.getOptionId(),
                    result.getReleasedSeats(),
                    timestamp
            );
            redisEventPublisher.publishToRoom(
                    SeatBroadcastEvent.EventType.SEAT_RELEASED,
                    result.getPerformanceId(),
                    result.getOptionId(),
                    message
            );
        }
    }

    private String determineFailureReason(Long performanceId, Long optionId, java.util.List<Long> failedSeats) {
        for (Long seatId : failedSeats) {
            if (seatStore.isSold(performanceId, optionId, seatId)) {
                return "이미 판매된 좌석이 포함되어 있습니다.";
            }
        }
        return "이미 선점된 좌석이 포함되어 있습니다.";
    }
}
