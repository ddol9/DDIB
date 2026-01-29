package com.a406.ddib.queue.domain.queue.model.enums;

public enum QueueRequestStatus {
    REJECT, // 대기열에 진입하지 않은 사용자
    WAITING, // 대기열에서 대기 중
    ISSUED // 토큰 발급 완료
}
