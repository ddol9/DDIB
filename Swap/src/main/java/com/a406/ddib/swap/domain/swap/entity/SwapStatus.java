package com.a406.ddib.swap.domain.swap.entity;

import java.util.Arrays;

public enum SwapStatus {
    OPEN,
    CLOSED,
    COMPLETED;

    // from() 메소드로 대소문자가 섞인 문자열이 들어와도 정확한 Enum으로 변환
    public static SwapStatus from(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return Arrays.stream(values())
                .filter(status -> status.name().equalsIgnoreCase(value))
                .findFirst()
                .orElse(null);
    }
}
