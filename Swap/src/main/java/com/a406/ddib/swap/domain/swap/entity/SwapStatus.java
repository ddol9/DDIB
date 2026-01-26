package com.a406.ddib.swap.domain.swap.entity;

import java.util.Arrays;

public enum SwapStatus {
    OPEN,
    CLOSED;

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
