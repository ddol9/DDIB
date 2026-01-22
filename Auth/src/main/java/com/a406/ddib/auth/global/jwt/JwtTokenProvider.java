package com.a406.ddib.auth.global.jwt;

import com.a406.ddib.auth.global.enums.JwtTokenType;
import com.a406.ddib.auth.global.enums.Provider;
import com.a406.ddib.auth.global.enums.Role;
import com.a406.ddib.auth.global.exception.CustomException;
import com.a406.ddib.auth.global.exception.ErrorCode;
import io.jsonwebtoken.*;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import com.a406.ddib.auth.global.config.properties.JwtProperties;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

@Component
public class JwtTokenProvider {

    private static final String CLAIM_ISSUER = "ddib";
    private static final String CLAIM_AUDIENCE = "ddib";
    private static final String CLAIM_NAME = "name";
    private static final String CLAIM_ROLE = "role";
    private static final String CLAIM_TOKEN_TYPE = "tokenType";

    private final JwtProperties jwtProperties;
    private final Key signingKey;

    public JwtTokenProvider(JwtProperties jwtProperties) {
        this.jwtProperties = jwtProperties;
        this.signingKey = buildSigningKey(jwtProperties.secret());
    }

    public JwtTokenPair generateTokenPair(String userId, String name, Role role) {
        String accessToken = createToken(userId, name, role, JwtTokenType.ACCESS,
                jwtProperties.accessTokenValiditySeconds());
        String refreshToken = createToken(userId, name, role, JwtTokenType.REFRESH,
                jwtProperties.refreshTokenValiditySeconds());
        return new JwtTokenPair(accessToken, refreshToken);
    }

    public String createToken(String userId, String name, Role role, JwtTokenType tokenType, long validitySeconds) {
        Instant now = Instant.now();
        Instant expiry = now.plusSeconds(validitySeconds);

        return Jwts.builder()
                .setIssuer(CLAIM_ISSUER)
                .setSubject(userId)
                .setAudience(CLAIM_AUDIENCE)
                .setIssuedAt(Date.from(now))
                .setExpiration(Date.from(expiry))
                .claim(CLAIM_NAME, name)
                .claim(CLAIM_ROLE, role.name()) // Enum을 문자열로 명확히 변환한다.
                .claim(CLAIM_TOKEN_TYPE, tokenType.name())
                .setId(UUID.randomUUID().toString())
                .signWith(signingKey, SignatureAlgorithm.HS256)
                .compact();
    }

    public JwtPayload parseToken(String token) {
        try {
            Claims claims = Jwts.parser()
                    .setSigningKey(signingKey)
                    .build()
                    .parseClaimsJws(token)
                    .getBody();

            // Claim 추출 시 null 체크 및 타입 변환을 수행한다.
            String roleStr = claims.get(CLAIM_ROLE, String.class);
            Role role = (roleStr != null) ? Role.valueOf(roleStr) : null;

            String typeStr = claims.get(CLAIM_TOKEN_TYPE, String.class);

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
                    typeStr != null ? JwtTokenType.valueOf(typeStr) : null // tokenType 복원
            );
        } catch (ExpiredJwtException ex) {
            throw new CustomException(ErrorCode.TOKEN_EXPIRED);
        } catch (JwtException | IllegalArgumentException ex) {
            throw new CustomException(ErrorCode.INVALID_TOKEN);
        }
    }

    private Key buildSigningKey(String secret) {
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException("JWT signing key is not configured.");
        }
        byte[] keyBytes;
        try {
            keyBytes = Decoders.BASE64.decode(secret);
        } catch (Exception ex) {
            keyBytes = secret.getBytes(StandardCharsets.UTF_8);
        }
        return Keys.hmacShaKeyFor(keyBytes);
    }
}