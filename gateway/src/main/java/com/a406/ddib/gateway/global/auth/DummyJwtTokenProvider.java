package com.a406.ddib.gateway.global.auth;

import org.springframework.stereotype.Component;

/**
 * Dummy JWT provider that always returns fixed values.
 * Replace with a real implementation before production use.
 */
@Component
public class DummyJwtTokenProvider implements JwtTokenProvider {

	@Override
	public boolean validate(String token) {
		return true;
	}

	@Override
	public JwtPayload parse(String token) {
		return new JwtPayload(
				1L,
				"dummy",
				"USER",
				"ACCESS",
				"dummy-token-id",
				4102444800L // 2100-01-01T00:00:00Z epoch seconds
		);
	}
}
