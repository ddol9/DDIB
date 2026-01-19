package com.ssafy.ssafamine.global.jwt;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.ssafy.ddib.domain.user.vo.UserType;
import com.ssafy.ddib.global.config.properties.JwtProperties;
import com.ssafy.ddib.global.exception.CustomException;
import com.ssafy.ddib.global.jwt.JwtPayload;
import com.ssafy.ddib.global.jwt.JwtTokenPair;
import com.ssafy.ddib.global.jwt.JwtTokenProvider;
import com.ssafy.ddib.global.jwt.JwtTokenType;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JwtTokenProviderTest {

    private JwtTokenProvider jwtTokenProvider;

    @BeforeEach
    void setUp() {
        JwtProperties properties = new JwtProperties(
                "very-secret-jwt-signing-key-value-should-be-long-enough",
                60,
                1209600
        );
        jwtTokenProvider = new JwtTokenProvider(properties);
    }

    @Test
    void should_generate_and_parse_access_token() {
        JwtTokenPair tokens = jwtTokenProvider.generateTokenPair(1L, "tester", UserType.GUEST);

        JwtPayload payload = jwtTokenProvider.parseToken(tokens.accessToken());

        assertThat(payload.userId()).isEqualTo(1L);
        assertThat(payload.nickname()).isEqualTo("tester");
        assertThat(payload.userType()).isEqualTo(UserType.GUEST);
        assertThat(payload.tokenType()).isEqualTo(JwtTokenType.ACCESS);
    }

    @Test
    void should_throw_on_expired_token() {
        String expiredToken = jwtTokenProvider.createToken(2L, "expired", UserType.KAKAO, JwtTokenType.ACCESS, -1);

        assertThrows(CustomException.class, () -> jwtTokenProvider.parseToken(expiredToken));
    }
}
