package com.a406.ddib.gateway.global.auth;

/**
 * Minimal JWT payload representation used by the gateway.
 */
public record JwtPayload(
		Long userId,
		String username,
		String role,
		String tokenType,
		String tokenId,
		Long expiresAt // epoch seconds
) {
}
