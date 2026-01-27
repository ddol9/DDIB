package com.a406.ddib.realtime.domain.seat.repository;

import lombok.Getter;

import java.util.Optional;

/**
 * Redis 좌석 관련 키 생성/파싱 유틸리티
 * 키 포맷 변경 시 이 클래스만 수정하면 됨
 */
public final class SeatRedisKey {

    // Key Prefixes & Patterns
    private static final String PERFORMANCE = "performance";
    private static final String OPTION = "option";
    private static final String SEAT = "seat";
    private static final String LOCK = "lock";
    private static final String USER = "user";
    private static final String QUEUE_TOKEN = "queue_token";
    private static final String OCCUPIED_SEATS = "occupied:seats";
    private static final String SOLD_SEATS = "sold:seats";

    private SeatRedisKey() {
    }

    // ==================== Key Builders ====================

    /**
     * 공연-회차 prefix: performance:{id}:option:{id}
     */
    public static String performanceOption(Long performanceId, Long optionId) {
        return PERFORMANCE + ":" + performanceId + ":" + OPTION + ":" + optionId;
    }

    /**
     * 좌석 Lock 키: performance:{id}:option:{id}:seat:lock:{seatId}
     */
    public static String seatLock(Long performanceId, Long optionId, Long seatId) {
        return performanceOption(performanceId, optionId) + ":" + SEAT + ":" + LOCK + ":" + seatId;
    }

    /**
     * 점유 좌석 Set 키: performance:{id}:option:{id}:occupied:seats
     */
    public static String occupiedSeats(Long performanceId, Long optionId) {
        return performanceOption(performanceId, optionId) + ":" + OCCUPIED_SEATS;
    }

    /**
     * 판매 완료 좌석 Set 키: performance:{id}:option:{id}:sold:seats
     */
    public static String soldSeats(Long performanceId, Long optionId) {
        return performanceOption(performanceId, optionId) + ":" + SOLD_SEATS;
    }

    /**
     * 큐 토큰 키: performance:{id}:option:{id}:queue_token:{tokenId}
     */
    public static String queueToken(Long performanceId, Long optionId, String tokenId) {
        return performanceOption(performanceId, optionId) + ":" + QUEUE_TOKEN + ":" + tokenId;
    }

    /**
     * 사용자 토큰 역인덱스 키: user:{userId}:performance:{id}:option:{id}:queue_token
     */
    public static String userQueueToken(Long userId, Long performanceId, Long optionId) {
        return USER + ":" + userId + ":" + performanceOption(performanceId, optionId) + ":" + QUEUE_TOKEN;
    }

    // ==================== Key Parsing ====================

    /**
     * 좌석 Lock 키인지 확인
     */
    public static boolean isSeatLockKey(String key) {
        return key != null && key.contains(":" + SEAT + ":" + LOCK + ":");
    }

    /**
     * 좌석 Lock 키에서 정보 추출
     * 형식: performance:{id}:option:{id}:seat:lock:{seatId}
     */
    public static Optional<ParsedSeatLockKey> parseSeatLockKey(String key) {
        if (key == null) {
            return Optional.empty();
        }

        String[] parts = key.split(":");
        // performance:1:option:2:seat:lock:5 = 7 parts
        if (parts.length != 7) {
            return Optional.empty();
        }

        if (!PERFORMANCE.equals(parts[0]) || !OPTION.equals(parts[2])
                || !SEAT.equals(parts[4]) || !LOCK.equals(parts[5])) {
            return Optional.empty();
        }

        try {
            Long performanceId = Long.parseLong(parts[1]);
            Long optionId = Long.parseLong(parts[3]);
            Long seatId = Long.parseLong(parts[6]);
            return Optional.of(new ParsedSeatLockKey(performanceId, optionId, seatId));
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }

    /**
     * 파싱된 좌석 Lock 키 정보
     */
    @Getter
    public static class ParsedSeatLockKey {
        private final Long performanceId;
        private final Long optionId;
        private final Long seatId;

        public ParsedSeatLockKey(Long performanceId, Long optionId, Long seatId) {
            this.performanceId = performanceId;
            this.optionId = optionId;
            this.seatId = seatId;
        }
    }
}
