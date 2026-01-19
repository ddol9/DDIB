package com.a406.ddib.global.jwt;

public record JwtTokenPair(
                String accessToken,
                String refreshToken) {
}
