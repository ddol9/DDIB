package com.a406.ddib.gateway.global.jwt;

import java.time.Instant;

/**
 * Minimal JWT payload representation used by the gateway.
 */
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
		String tokenType
) {
}
