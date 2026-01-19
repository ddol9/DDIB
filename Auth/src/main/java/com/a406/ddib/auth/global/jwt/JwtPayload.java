package com.a406.ddib.auth.global.jwt;

import java.time.Instant;

public record JwtPayload(
        String issuer,
        String subject,
        String audience,
        Instant expiresAt,
        Instant issuedAt,
        String jti,

        String userId,
        String name,
        String role,
        JwtTokenType tokenType
) {
}
