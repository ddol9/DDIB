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
    private static final String QUEUE_TOKEN = "queueToken";
    private static final String OCCUPIED_SEATS = "occupied:seats";
    private static final String SOLD_SEATS = "sold:seats";
    private static final String GOING_TO_PAYMENT = "goingToPayment";

    private SeatRedisKey() {
    }

    // ==================== Key Builders ====================

    /**
     * Redis Cluster hash slot 정렬용 hash tag
     */
    public static String scopeTag(Long performanceId, Long optionId) {
        return "{po-" + performanceId + "-" + optionId + "}";
    }

    /**
     * 공연-회차 prefix: performance:{id}:option:{id}:{hashTag}
     */
    public static String performanceOption(Long performanceId, Long optionId) {
        return PERFORMANCE + ":" + performanceId + ":" + OPTION + ":" + optionId + ":" + scopeTag(performanceId, optionId);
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

    /**
     * 결제 이동 플래그 키: user:{userId}:performance:{id}:option:{id}:{hashTag}:goingToPayment
     */
    public static String goingToPayment(Long userId, Long performanceId, Long optionId) {
        return USER + ":" + userId + ":" + performanceOption(performanceId, optionId) + ":" + GOING_TO_PAYMENT;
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
     * 형식:
     * - before: performance:{id}:option:{id}:seat:lock:{seatId}
     * - after : performance:{id}:option:{id}:{hashTag}:seat:lock:{seatId}
     */
    public static Optional<ParsedSeatLockKey> parseSeatLockKey(String key) {
        if (key == null) {
            return Optional.empty();
        }

        String[] parts = key.split(":");
        try {
            // before: performance:1:option:2:seat:lock:5
            if (parts.length == 7
                    && PERFORMANCE.equals(parts[0])
                    && OPTION.equals(parts[2])
                    && SEAT.equals(parts[4])
                    && LOCK.equals(parts[5])) {
                Long performanceId = Long.parseLong(parts[1]);
                Long optionId = Long.parseLong(parts[3]);
                Long seatId = Long.parseLong(parts[6]);
                return Optional.of(new ParsedSeatLockKey(performanceId, optionId, seatId));
            }

            // after: performance:1:option:2:{po-1-2}:seat:lock:5
            if (parts.length == 8
                    && PERFORMANCE.equals(parts[0])
                    && OPTION.equals(parts[2])
                    && isScopeTag(parts[4])
                    && SEAT.equals(parts[5])
                    && LOCK.equals(parts[6])) {
                Long performanceId = Long.parseLong(parts[1]);
                Long optionId = Long.parseLong(parts[3]);
                Long seatId = Long.parseLong(parts[7]);
                return Optional.of(new ParsedSeatLockKey(performanceId, optionId, seatId));
            }

            return Optional.empty();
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

    // ==================== Queue Token Key Parsing ====================

    /**
     * queueToken 키인지 확인
     * 형식: performance:{id}:option:{id}:queueToken:{tokenId}
     */
    public static boolean isQueueTokenKey(String key) {
        return key != null && key.contains(":" + QUEUE_TOKEN + ":") && !key.startsWith(USER);
    }

    /**
     * queueToken 키에서 정보 추출
     * 형식:
     * - before: performance:{id}:option:{id}:queueToken:{tokenId}
     * - after : performance:{id}:option:{id}:{hashTag}:queueToken:{tokenId}
     */
    public static Optional<ParsedQueueTokenKey> parseQueueTokenKey(String key) {
        if (key == null) {
            return Optional.empty();
        }

        String[] parts = key.split(":");
        try {
            // before: performance:1:option:2:queueToken:abc123
            if (parts.length == 6
                    && PERFORMANCE.equals(parts[0])
                    && OPTION.equals(parts[2])
                    && QUEUE_TOKEN.equals(parts[4])) {
                Long performanceId = Long.parseLong(parts[1]);
                Long optionId = Long.parseLong(parts[3]);
                String tokenId = parts[5];
                return Optional.of(new ParsedQueueTokenKey(performanceId, optionId, tokenId));
            }

            // after: performance:1:option:2:{po-1-2}:queueToken:abc123
            if (parts.length == 7
                    && PERFORMANCE.equals(parts[0])
                    && OPTION.equals(parts[2])
                    && isScopeTag(parts[4])
                    && QUEUE_TOKEN.equals(parts[5])) {
                Long performanceId = Long.parseLong(parts[1]);
                Long optionId = Long.parseLong(parts[3]);
                String tokenId = parts[6];
                return Optional.of(new ParsedQueueTokenKey(performanceId, optionId, tokenId));
            }

            return Optional.empty();
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }

    /**
     * 파싱된 queueToken 키 정보
     */
    @Getter
    public static class ParsedQueueTokenKey {
        private final Long performanceId;
        private final Long optionId;
        private final String tokenId;

        public ParsedQueueTokenKey(Long performanceId, Long optionId, String tokenId) {
            this.performanceId = performanceId;
            this.optionId = optionId;
            this.tokenId = tokenId;
        }
    }

    // ==================== User Queue Token Key Parsing ====================

    /**
     * user:queueToken 키인지 확인
     * 형식: user:{userId}:performance:{id}:option:{id}:queueToken
     */
    public static boolean isUserQueueTokenKey(String key) {
        return key != null && key.startsWith(USER + ":") && key.endsWith(":" + QUEUE_TOKEN);
    }

    /**
     * user:queueToken 키에서 정보 추출
     * 형식:
     * - before: user:{userId}:performance:{id}:option:{id}:queueToken
     * - after : user:{userId}:performance:{id}:option:{id}:{hashTag}:queueToken
     */
    public static Optional<ParsedUserQueueTokenKey> parseUserQueueTokenKey(String key) {
        if (key == null) {
            return Optional.empty();
        }

        String[] parts = key.split(":");
        try {
            // before: user:123:performance:1:option:2:queueToken
            if (parts.length == 7
                    && USER.equals(parts[0])
                    && PERFORMANCE.equals(parts[2])
                    && OPTION.equals(parts[4])
                    && QUEUE_TOKEN.equals(parts[6])) {
                Long userId = Long.parseLong(parts[1]);
                Long performanceId = Long.parseLong(parts[3]);
                Long optionId = Long.parseLong(parts[5]);
                return Optional.of(new ParsedUserQueueTokenKey(userId, performanceId, optionId));
            }

            // after: user:123:performance:1:option:2:{po-1-2}:queueToken
            if (parts.length == 8
                    && USER.equals(parts[0])
                    && PERFORMANCE.equals(parts[2])
                    && OPTION.equals(parts[4])
                    && isScopeTag(parts[6])
                    && QUEUE_TOKEN.equals(parts[7])) {
                Long userId = Long.parseLong(parts[1]);
                Long performanceId = Long.parseLong(parts[3]);
                Long optionId = Long.parseLong(parts[5]);
                return Optional.of(new ParsedUserQueueTokenKey(userId, performanceId, optionId));
            }

            return Optional.empty();
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }

    private static boolean isScopeTag(String value) {
        return value != null && value.startsWith("{po-") && value.endsWith("}");
    }

    /**
     * 파싱된 user:queueToken 키 정보
     */
    @Getter
    public static class ParsedUserQueueTokenKey {
        private final Long userId;
        private final Long performanceId;
        private final Long optionId;

        public ParsedUserQueueTokenKey(Long userId, Long performanceId, Long optionId) {
            this.userId = userId;
            this.performanceId = performanceId;
            this.optionId = optionId;
        }
    }

}
