package com.a406.ddib.ticketing.domain.seat.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class SeatService {

//    private final RedisTemplate<String, Object> redisTemplate;

    /**
     * 전체 좌석 현황 조회
     */
    public Object getSeats(Long eventId) {
        // TODO: DB에서 기본 좌석 배치 정보 조회

        // TODO: Redis에서 현재 '선점(Temporary Lock)' 상태인 좌석 정보 조회 및 병합

        return "좌석_리스트_반환";
    }

    /**
     * 좌석 선점 처리 (핵심 로직)
     */
    public void occupySeat(Long eventId, Long seatId, String userId) {
        // TODO: Redis SETNX(Set if Not Exists) 등을 활용하여 동시성 제어 (Key: seatId, Value: userId)
        // boolean isLocked = redisTemplate.opsForValue().setIfAbsent("seat_lock:" + seatId, userId, Duration.ofMinutes(5));

        /*
        if (isLocked) {
             1. 선점 성공 시:
             TODO: 나에게는 "성공" 메시지 전송 (/queue/seat/user/{userId})
             TODO: 같은 구역을 보고 있는 타인들에게는 "좌석 잠김(Unavailable)" 상태 브로드캐스팅 (/topic/event/{eventId}/seats)

             // SFU 연동이 필요한 경우 여기서 시그널링 서버로 이벤트 발행 가능
        } else {
             2. 선점 실패 시 (이미 타인이 선점):
             TODO: 나에게 "실패(이미 선택된 좌석)" 에러 메시지 전송
        }
        */
    }

    /**
     * 좌석 선점 해제
     */
    public void releaseSeat(Long eventId, Long seatId, String userId) {
        // TODO: 요청한 유저가 실제 해당 좌석의 소유자인지 검증 (Redis 값 확인)

        // TODO: 검증 통과 시 Redis에서 Key 삭제

        // TODO: 해당 좌석이 다시 "예약 가능" 상태가 되었음을 타인들에게 브로드캐스팅 (/topic/event/{eventId}/seats)
    }

    /**
     * 5분 타임아웃 처리 (스케줄러 또는 Redis Key Expiration Event 활용)
     */
    public void handleSeatTimeout(String key) {
        // TODO: Redis Key 만료 이벤트 리스너를 통해 선점 시간이 끝난 좌석을 감지

        // TODO: 해당 좌석의 상태를 'Available'로 변경하고 클라이언트들에게 브로드캐스팅
    }
}