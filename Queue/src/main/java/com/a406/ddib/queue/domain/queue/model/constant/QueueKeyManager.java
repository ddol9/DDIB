package com.a406.ddib.queue.domain.queue.model.constant;

/**
 * Redis 키를 생성하고 관리하는 유틸리티 클래스.
 * 모든 키 생성 로직을 중앙에서 관리하여 일관성을 유지하고 유지보수성을 높입니다.
 */
public final class QueueKeyManager {

    private static final String WAITING_QUEUE_PREFIX = "queue:waiting:option:";
    private static final String ACTIVE_TOKEN_PREFIX = "option:";
    private static final String USER_TOKEN_PREFIX = "user:";

    private static final String WAITING_QUEUE_PATTERN = "queue:waiting:option:*";
    private static final String OPTION_PART = "option:";
    private static final String QUEUE_TOKEN_PART = ":queueToken";
    private static final String QUEUE_TOKEN_PATTERN_SUFFIX = ":queueToken:*";

    private QueueKeyManager() {
        // Prevent instantiation
    }

    /**
     * 대기열 ZSET의 키를 생성합니다.
     * "queue:waiting:option:{optionId}"
     */
    public static String getWaitingQueueKey(Long performanceId, Long optionId) {
        return WAITING_QUEUE_PREFIX + optionId;
    }

    /**
     * 스케줄러가 대기열을 찾기 위해 사용하는 스캔 패턴을 반환합니다.
     */
    public static String getWaitingQueueScanPattern() {
        return WAITING_QUEUE_PATTERN;
    }

    /**
     * 활성 유저의 토큰 정보를 저장하는 키를 생성합니다. (Value)
     * "option:{optionId}:queueToken:{queueToken}"
     */
    public static String getActiveTokenKey(Long performanceId, Long optionId, String queueToken) {
        return ACTIVE_TOKEN_PREFIX + optionId + QUEUE_TOKEN_PART + ":" + queueToken;
    }

    /**
     * 특정 공연/옵션의 활성 토큰 개수를 세기 위한 스캔 패턴을 생성합니다.
     * "option:{optionId}:queueToken:*"
     */
    public static String getActiveTokenScanPattern(Long performanceId, Long optionId) {
        return ACTIVE_TOKEN_PREFIX + optionId + QUEUE_TOKEN_PATTERN_SUFFIX;
    }

    /**
     * 사용자 ID를 통해 발급된 토큰을 조회하기 위한 키를 생성합니다. (Value)
     * "user:{userId}:option:{optionId}:queueToken"
     */
    public static String getUserTokenKey(Long userId, Long performanceId, Long optionId) {
        return USER_TOKEN_PREFIX + userId + ":" + OPTION_PART + optionId + QUEUE_TOKEN_PART;
    }

    /**
     * 대기열 키에서 optionId를 추출합니다.
     * @param waitingQueueKey "queue:waiting:option:{optionId}" 형식의 키
     * @return optionId
     */
    public static Long getOptionIdFromKey(String waitingQueueKey) {
        // key format: "queue:waiting:option:{optionId}"
        String[] parts = waitingQueueKey.split(":");
        if (parts.length != 4 || !"option".equals(parts[2])) {
            throw new IllegalArgumentException("Invalid waiting queue key format: " + waitingQueueKey);
        }
        return Long.parseLong(parts[3]);
    }
}
