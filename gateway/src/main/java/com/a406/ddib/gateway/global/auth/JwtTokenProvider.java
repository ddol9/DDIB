package com.a406.ddib.gateway.global.auth;

/**
 * JWT validation and parsing contract for the gateway.
 */
public interface JwtTokenProvider {

	/**
	 * Validate signature, issuer/audience, and expiry.
	 * @param token raw JWT string (without Bearer prefix)
	 * @return true when the token is structurally valid and not expired
	 */
	boolean validate(String token);

	/**
	 * Decode token claims into a normalized payload. Should be called after {@link #validate(String)}.
	 * @param token raw JWT string (without Bearer prefix)
	 * @return normalized payload extracted from token claims
	 */
	JwtPayload parse(String token);

	/**
	 * Extract raw token from Authorization header if prefixed with Bearer.
	 * @param authorizationHeader value of Authorization header
	 * @return raw token or null when header is absent/invalid
	 */
	default String resolveFromAuthorization(String authorizationHeader) {
		if (authorizationHeader == null) {
			return null;
		}
		final String prefix = "Bearer ";
		if (authorizationHeader.regionMatches(true, 0, prefix, 0, prefix.length())) {
			return authorizationHeader.substring(prefix.length()).trim();
		}
		return null;
	}
}
