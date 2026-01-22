package com.a406.ddib.auth.global.jwt;

public record JwtTokenPair(
        String accessToken,
        String refreshToken
) {
}
