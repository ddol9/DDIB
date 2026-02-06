package com.a406.ddib.ticketing.global.model.constant;

import org.springframework.stereotype.Component;

@Component
public class QueueKeyManager {

    // 1. 유저 토큰 관리
    public String getQueueTokenKey(long performanceId, long optionId, String token) {
        return String.format("option:%d:queueToken:%s", optionId, token);
    }

    public String getUserQueueTokenKey(long userId, long performanceId, long optionId) {
        return String.format("user:%d:option:%d:queueToken", userId, optionId);
    }

    // 2. 좌석 기본 정보
    public String getSeatInfoKey(long performanceId, long optionId) {
        return String.format("option:%d:seats:info", optionId);
    }

    // 3. 판매 완료 좌석
    public String getSoldSeatsKey(long performanceId, long optionId) {
        return String.format("option:%d:sold:seats", optionId);
    }

    // 4. 점유 중인 좌석
    public String getOccupiedSeatsKey(long performanceId, long optionId) {
        return String.format("option:%d:occupied:seats", optionId);
    }

    // 5. 좌석 Lock
    public String getSeatLockKey(long performanceId, long optionId, long seatId) {
        return String.format("option:%d:seat:lock:%d", optionId, seatId);
    }
}
