package com.a406.ddib.realtime.domain.seat.dto.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Redis Pub/Sub로 전달할 좌석 이벤트
 * 분산 서버 환경에서 모든 RealTime 서버가 이벤트를 수신하고
 * 각자의 WebSocket 세션에 브로드캐스트
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SeatBroadcastEvent {

    /**
     * 이벤트 타입
     */
    private EventType eventType;

    /**
     * 공연 ID
     */
    private Long performanceId;

    /**
     * 옵션 ID (회차 정보)
     */
    private Long optionId;

    /**
     * 사용자 ID (개인 메시지 전송 시 사용, null이면 룸 브로드캐스트)
     */
    private Long userId;

    /**
     * 실제 메시지 payload (JSON으로 직렬화됨)
     */
    private Object payload;

    /**
     * 이벤트 타입
     */
    public enum EventType {
        SEAT_LOCKED,    // 좌석 Lock 성공
        SEAT_RELEASED,  // 좌석 해제
        SEAT_EXPIRED,   // 좌석 Lock 만료
        SEAT_SOLD       // 좌석 판매 완료
    }

    public static SeatBroadcastEvent of(EventType eventType, Long performanceId, Long optionId, Object payload) {
        return SeatBroadcastEvent.builder()
                .eventType(eventType)
                .performanceId(performanceId)
                .optionId(optionId)
                .payload(payload)
                .build();
    }

    public static SeatBroadcastEvent forUser(EventType eventType, Long userId, Object payload) {
        return SeatBroadcastEvent.builder()
                .eventType(eventType)
                .userId(userId)
                .payload(payload)
                .build();
    }
}
