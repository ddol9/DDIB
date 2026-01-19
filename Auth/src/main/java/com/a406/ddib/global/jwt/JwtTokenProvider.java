package com.a406.ddib.global.jwt;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jws;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Component;

import com.a406.ddib.domain.auth.exception.AuthErrorCode;
import com.a406.ddib.domain.user.vo.UserType;
import com.a406.ddib.global.config.properties.JwtProperties;
import com.a406.ddib.global.exception.CustomException;

import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

@Component
public class JwtTokenProvider {

    private static final String CLAIM_NICKNAME = "nickname";
    private static final String CLAIM_USER_TYPE = "userType";
    private static final String CLAIM_TOKEN_TYPE = "tokenType";

    private final JwtProperties jwtProperties;
    private final Key signingKey;

    public JwtTokenProvider(JwtProperties jwtProperties) {
        this.jwtProperties = jwtProperties;
        this.signingKey = buildSigningKey(jwtProperties.secret());
    }

    public JwtTokenPair generateTokenPair(Long userId, String nickname, UserType userType) {
        String accessToken = createToken(userId, nickname, userType, JwtTokenType.ACCESS,
                jwtProperties.accessTokenValiditySeconds());
        String refreshToken = createToken(userId, nickname, userType, JwtTokenType.REFRESH,
                jwtProperties.refreshTokenValiditySeconds());
        return new JwtTokenPair(accessToken, refreshToken);
    }

    public String createToken(Long userId, String nickname, UserType userType, JwtTokenType tokenType, long validitySeconds) {
        Instant now = Instant.now();
        Instant expiry = now.plusSeconds(validitySeconds);
        return Jwts.builder()
                .setSubject(String.valueOf(userId))
                .setIssuedAt(Date.from(now))
                .setExpiration(Date.from(expiry))
                .claim(CLAIM_NICKNAME, nickname)
                .claim(CLAIM_USER_TYPE, userType.name())
                .claim(CLAIM_TOKEN_TYPE, tokenType.name())
                .setId(UUID.randomUUID().toString())
                .signWith(signingKey, SignatureAlgorithm.HS256)
                .compact();
    }

    public JwtPayload parseToken(String token) {
        try {
            Jws<Claims> claimsJws = Jwts.parserBuilder()
                    .setSigningKey(signingKey)
                    .build()
                    .parseClaimsJws(token);
            Claims claims = claimsJws.getBody();
            Long userId = Long.valueOf(claims.getSubject());
            String nickname = claims.get(CLAIM_NICKNAME, String.class);
            String userTypeString = claims.get(CLAIM_USER_TYPE, String.class);
            String tokenTypeString = claims.get(CLAIM_TOKEN_TYPE, String.class);
            String tokenId = claims.getId();
            Instant expiresAt = claims.getExpiration().toInstant();

            JwtTokenType tokenType = JwtTokenType.valueOf(tokenTypeString);
            UserType userType = UserType.valueOf(userTypeString);

            return new JwtPayload(userId, nickname, userType, tokenType, tokenId, expiresAt);
        } catch (ExpiredJwtException ex) {
            throw new CustomException(AuthErrorCode.TOKEN_EXPIRED);
        } catch (Exception ex) {
            throw new CustomException(AuthErrorCode.INVALID_TOKEN);
        }
    }

    private Key buildSigningKey(String secret) {
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException("JWT signing key (jwt.secret) is not configured.");
        }

        byte[] keyBytes;
        try {
            keyBytes = Decoders.BASE64.decode(secret);
        } catch (IllegalArgumentException ex) {
            keyBytes = secret.getBytes(StandardCharsets.UTF_8);
        }

        try {
            return Keys.hmacShaKeyFor(keyBytes);
        } catch (IllegalArgumentException ex) {
            throw new IllegalStateException("A valid-length JWT signing key is required.", ex);
        }
    }
}
