package com.a406.ddib.realtime.domain.seat.repository;

import com.a406.ddib.realtime.domain.seat.dto.TokenInfo;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * 좌석 저장소 인터페이스
 * TTL/prefix/설정을 구현체 내부에서 관리하여 외부 의존성 최소화
 * 테스트 시 Mock 구현체로 교체 용이
 */
public interface SeatStore {

    // ==================== QueueToken TTL 조회 ====================

    /**
     * 사용자의 queueToken 남은 TTL 조회 (초 단위)
     * @return TTL 초, 키가 없으면 -2, 만료가 없으면 -1
     */
    long getQueueTokenTtl(Long userId, Long performanceId, Long optionId);

    // ==================== Queue Token Operations ====================

    void saveToken(Long performanceId, Long optionId, String tokenId, Long userId, int ttlSeconds);

    Optional<TokenInfo> findToken(Long performanceId, Long optionId, String tokenId);

    void deleteToken(Long performanceId, Long optionId, String tokenId);

    Optional<String> findTokenIdByUser(Long userId, Long performanceId, Long optionId);

    Optional<Long> findUserIdByToken(Long performanceId, Long optionId, String tokenId);

    /**
     * 토큰 만료 후 역인덱스 키 정리 (tokenToUser, userQueueToken)
     * 메인 토큰이 이미 만료된 후 호출
     */
    void deleteTokenMappings(Long performanceId, Long optionId, String tokenId, Long userId);

    // ==================== Seat Lock Operations ====================

    boolean lockSeat(Long performanceId, Long optionId, Long seatId, Long userId);

    boolean releaseSeat(Long performanceId, Long optionId, Long seatId, Long userId);

    void forceReleaseSeat(Long performanceId, Long optionId, Long seatId);

    Optional<Long> getSeatLockHolder(Long performanceId, Long optionId, Long seatId);

    boolean isSeatLocked(Long performanceId, Long optionId, Long seatId);

    // ==================== Occupied Seats Operations ====================

    void addOccupiedSeat(Long performanceId, Long optionId, Long seatId);

    void addOccupiedSeats(Long performanceId, Long optionId, List<Long> seatIds);

    void removeOccupiedSeat(Long performanceId, Long optionId, Long seatId);

    void removeOccupiedSeats(Long performanceId, Long optionId, List<Long> seatIds);

    Set<Long> getOccupiedSeats(Long performanceId, Long optionId);

    boolean isOccupied(Long performanceId, Long optionId, Long seatId);

    // ==================== Sold Seats Operations ====================

    void addSoldSeat(Long performanceId, Long optionId, Long seatId);

    void addSoldSeats(Long performanceId, Long optionId, List<Long> seatIds);

    Set<Long> getSoldSeats(Long performanceId, Long optionId);

    boolean isSold(Long performanceId, Long optionId, Long seatId);

    // ==================== User Seat Operations ====================

    /**
     * 특정 유저가 점유한 좌석 목록 조회 (occupied:seats 순회하며 holder 확인)
     */
    Set<Long> getMyLockedSeats(Long userId, Long performanceId, Long optionId);

    /**
     * 특정 유저의 모든 좌석 강제 해제 (queueToken 만료 시 사용)
     * @return 해제된 좌석 ID 목록
     */
    Set<Long> forceReleaseAllSeatsForUser(Long userId, Long performanceId, Long optionId);
}
