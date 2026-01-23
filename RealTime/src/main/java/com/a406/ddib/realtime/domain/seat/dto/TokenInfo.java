package com.a406.ddib.realtime.domain.seat.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TokenInfo {
    private String tokenId;
    private Long userId;
    private Long performanceId;
    private Long optionId;
    private long expiresAt;

    public boolean isExpired() {
        return System.currentTimeMillis() / 1000 >= expiresAt;
    }
}
