package com.a406.ddib.auth.global.jwt;

import com.a406.ddib.auth.global.enums.JwtTokenType;
import com.a406.ddib.auth.global.enums.Provider;
import com.a406.ddib.auth.global.enums.Role;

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
        Role role,
        JwtTokenType tokenType
) {
}
