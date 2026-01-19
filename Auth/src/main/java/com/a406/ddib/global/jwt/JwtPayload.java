package com.a406.ddib.global.jwt;

import java.time.Instant;

import com.a406.ddib.domain.user.vo.UserType;

public record JwtPayload(
        Long userId,
        String nickname,
        UserType userType,
        JwtTokenType tokenType,
        String tokenId,
        Instant expiresAt
) {
}
