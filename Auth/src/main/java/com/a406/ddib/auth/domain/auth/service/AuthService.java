package com.a406.ddib.auth.domain.auth.service;



import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.a406.ddib.auth.domain.auth.client.GoogleClient;
import com.a406.ddib.auth.domain.auth.client.KakaoClient;
import com.a406.ddib.auth.domain.auth.client.dto.GoogleProfile;
import com.a406.ddib.auth.domain.auth.client.dto.KakaoProfile;
import com.a406.ddib.auth.domain.auth.dto.LoginResponse;
import com.a406.ddib.auth.domain.auth.dto.TokenResponse;
import com.a406.ddib.auth.domain.auth.dto.UserResponse;
import com.a406.ddib.auth.global.config.properties.JwtProperties;
import com.a406.ddib.auth.global.enums.JwtTokenType;
import com.a406.ddib.auth.global.exception.CustomException;
import com.a406.ddib.auth.global.exception.ErrorCode;
import com.a406.ddib.auth.global.jwt.JwtPayload;
import com.a406.ddib.auth.global.jwt.JwtTokenPair;
import com.a406.ddib.auth.global.jwt.JwtTokenProvider;
import com.a406.ddib.auth.global.model.UserVO;

import com.a406.ddib.auth.global.token.TokenStore;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuthService {

    private final KakaoClient kakaoClient;
    private final GoogleClient googleClient;
    private final UserService userService;
    private final JwtTokenProvider jwtTokenProvider;
    private final TokenStore tokenStore;
    private final JwtProperties jwtProperties;

    @Transactional
    public LoginResponse loginWithProvider(String provider, String code) {
        UserVO user;

        if("kakao".equalsIgnoreCase(provider)) {
            KakaoProfile profile = kakaoClient.fetchProfile(code);
            user = userService.getOrCreateUser("kakao", profile.kakaoId(), profile.nickname());
        } else if ("google".equalsIgnoreCase(provider)) {
            GoogleProfile profile = googleClient.fetchProfile(code);
            user = userService.getOrCreateUser("google", profile.sub(), profile.name());
        } else {
            throw new CustomException(ErrorCode.INVALID_PROVIDER);
        }

        JwtTokenPair tokenPair = jwtTokenProvider.generateTokenPair(user.getUserId(), user.getName(), user.getRole());
        tokenStore.saveRefreshToken(user.getUserId(), tokenPair.refreshToken(), jwtProperties.refreshTokenValiditySeconds());

        return LoginResponse.of(tokenPair.accessToken(), tokenPair.refreshToken(), UserResponse.from(user));
    }

    @Transactional
    public TokenResponse refresh(String refreshToken) {
        JwtPayload payload = jwtTokenProvider.parseToken(refreshToken);

        if (payload.tokenType() != JwtTokenType.REFRESH) {
            throw new CustomException(ErrorCode.INVALID_TOKEN);
        }

        String storedRefreshToken = tokenStore.getRefreshToken(payload.userId());
        if (storedRefreshToken == null || !storedRefreshToken.equals(refreshToken)) {
            throw new CustomException(ErrorCode.REFRESH_TOKEN_NOT_FOUND);
        }

        UserVO user = userService.getByUserId(payload.userId());
        JwtTokenPair newTokens = jwtTokenProvider.generateTokenPair(user.getUserId(), user.getName(), user.getRole());
        tokenStore.saveRefreshToken(user.getUserId(), newTokens.refreshToken(), jwtProperties.refreshTokenValiditySeconds());

        return TokenResponse.of(newTokens.accessToken(), newTokens.refreshToken());
    }

    public String getLoginUrl(String provider) {
        if ("kakao".equalsIgnoreCase(provider)) {
            return kakaoClient.getLoginUrl();
        } else if ("google".equalsIgnoreCase(provider)) {
            return googleClient.getLoginUrl();
        } else {
            throw new CustomException(ErrorCode.INVALID_PROVIDER);
        }
    }

    public void logout(String accessToken) {
        JwtPayload payload = jwtTokenProvider.parseToken(accessToken);
        
        // Refresh Token 삭제
        tokenStore.deleteRefreshToken(payload.userId());

        // Access Token 남은 시간만큼 블랙리스트 등록
        long remainingSeconds = java.time.Instant.now().until(payload.expiresAt(), java.time.temporal.ChronoUnit.SECONDS);
        if (remainingSeconds > 0) {
            tokenStore.blacklistToken(accessToken, remainingSeconds);
        }
    }
}
