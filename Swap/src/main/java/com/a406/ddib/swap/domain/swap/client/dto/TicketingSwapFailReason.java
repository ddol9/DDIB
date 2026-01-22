package com.a406.ddib.swap.domain.swap.client.dto;

import java.util.Arrays;

// Ticketing이 “교환 실행 실패”할 때 왜 실패했는지를 표준화한 enum
public enum TicketingSwapFailReason {
    PRICE_MISMATCH,
    STATE_INVALID,
    ALREADY_TRADED,
    LOCK_TIMEOUT;

    // Ticketing이 문자열로 reason을 내려주더라도 enum으로 안전하게 파싱하기 위함
    public static TicketingSwapFailReason fromValue(String value) {
        // 받은 값이 없거나 공백이면 null 반환
        if (value == null || value.isBlank()) {
            return null;
        }

        // Enum의 4가지 이유를 대소문자 무시하며(IgnoreCase) value와 같은 값 찾기
        return Arrays.stream(values())
                .filter(reason -> reason.name().equalsIgnoreCase(value))
                .findFirst()
                .orElse(null);
    }
}
