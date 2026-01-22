package com.a406.ddib.gateway.global.jwt;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class JwtTokenProviderImpl implements JwtTokenProvider {
	private static final String CLAIM_NAME = "name";
	private static final String CLAIM_ROLE = "role";
	private static final String CLAIM_TOKEN_TYPE = "tokenType";

	private final JwtProperties properties;

	@Override
	public boolean validate(String token) {
		if (!StringUtils.hasText(token)) {
			return false;
		}
		try {
			parseClaims(token);
			return true;
		} catch (Exception ex) {
			return false;
		}
	}

	@Override
	public JwtPayload parse(String token) {
		Claims claims = parseClaims(token);
		// Claim 추출 시 null 체크 및 타입 변환을 수행한다.
		String role = claims.get(CLAIM_ROLE, String.class);
		String type = claims.get(CLAIM_TOKEN_TYPE, String.class);

		return new JwtPayload(
				claims.getIssuer(),
				claims.getSubject(),
				claims.getAudience() != null ? claims.getAudience().iterator().next() : null,
				claims.getExpiration().toInstant(),
				claims.getIssuedAt().toInstant(),
				claims.getId(),
				claims.getSubject(), // userId
				claims.get(CLAIM_NAME, String.class),
				role,
				type
		);
	}

	private Claims parseClaims(String token) {
//		SecretKey key = Keys.hmacShaKeyFor(properties.getSecret().getBytes(StandardCharsets.UTF_8));
		return Jwts.parser()
				.setSigningKey(properties.getSecret())
				.build()
				.parseClaimsJws(token)
				.getBody();
	}

	private Long asLong(Object value) {
		if (value instanceof Number num) {
			return num.longValue();
		}
		if (value instanceof String str && StringUtils.hasText(str)) {
			return Long.parseLong(str);
		}
		return null;
	}
}
