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

    // ==================== 설정 조회 ====================

    int getLockTtlSeconds();

    // ==================== Queue Token Operations ====================

    void saveToken(Long performanceId, Long optionId, String tokenId, Long userId, int ttlSeconds);

    Optional<TokenInfo> findToken(Long performanceId, Long optionId, String tokenId);

    void deleteToken(Long performanceId, Long optionId, String tokenId);

    Optional<String> findTokenIdByUser(Long userId, Long performanceId, Long optionId);

    // ==================== Seat Lock Operations ====================

    boolean lockSeat(Long performanceId, Long optionId, Long seatId, Long userId);

    boolean releaseSeat(Long performanceId, Long optionId, Long seatId, Long userId);

    void forceReleaseSeat(Long performanceId, Long optionId, Long seatId);

    Optional<Long> getSeatLockHolder(Long performanceId, Long optionId, Long seatId);

    boolean isSeatLocked(Long performanceId, Long optionId, Long seatId);

    long getSeatLockTtl(Long performanceId, Long optionId, Long seatId);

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
}
