package com.a406.ddib.domain.auth.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.a406.ddib.domain.auth.client.KakaoClient;
import com.a406.ddib.domain.auth.client.dto.KakaoProfile;
import com.a406.ddib.domain.auth.dto.KakaoLoginUrlResponse;
import com.a406.ddib.domain.auth.dto.LoginResponse;
import com.a406.ddib.domain.auth.dto.TokenResponse;
import com.a406.ddib.domain.auth.dto.UserResponse;
import com.a406.ddib.domain.auth.exception.AuthErrorCode;
import com.a406.ddib.domain.user.service.UserService;
import com.a406.ddib.domain.user.vo.UserVO;
import com.a406.ddib.global.config.properties.JwtProperties;
import com.a406.ddib.global.config.properties.KakaoProperties;
import com.a406.ddib.global.exception.CustomException;
import com.a406.ddib.global.jwt.JwtPayload;
import com.a406.ddib.global.jwt.JwtTokenPair;
import com.a406.ddib.global.jwt.JwtTokenProvider;
import com.a406.ddib.global.jwt.JwtTokenType;
import com.a406.ddib.global.security.AuthPrincipal;
import com.a406.ddib.global.token.TokenStore;

import java.time.Duration;
import java.time.Instant;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuthService {

    private final KakaoClient kakaoClient;
    private final UserService userService;
    private final JwtTokenProvider jwtTokenProvider;
    private final TokenStore tokenStore;
    private final JwtProperties jwtProperties;
    private final KakaoProperties kakaoProperties;

    @Transactional
    public LoginResponse loginWithKakao(String code) {
        KakaoProfile profile = kakaoClient.fetchProfile(code);
        UserVO user = userService.findByKakaoId(profile.kakaoId())
                .orElseGet(() -> userService.createKakaoUser(profile.kakaoId(), profile.nickname()));

        JwtTokenPair tokenPair = jwtTokenProvider.generateTokenPair(user.getId(), user.getNickname(), user.getUserType());
        tokenStore.saveRefreshToken(user.getId(), tokenPair.refreshToken(), jwtProperties.refreshTokenValiditySeconds());

        return LoginResponse.of(tokenPair.accessToken(), tokenPair.refreshToken(), UserResponse.from(user));
    }

    @Transactional
    public LoginResponse loginAsGuest(String nickname) {
        UserVO user = userService.createGuestUser(nickname);
        JwtTokenPair tokenPair = jwtTokenProvider.generateTokenPair(user.getId(), user.getNickname(), user.getUserType());
        tokenStore.saveRefreshToken(user.getId(), tokenPair.refreshToken(), jwtProperties.refreshTokenValiditySeconds());
        return LoginResponse.of(tokenPair.accessToken(), tokenPair.refreshToken(), UserResponse.from(user));
    }

    @Transactional
    public TokenResponse refresh(String refreshToken) {
        JwtPayload payload = jwtTokenProvider.parseToken(refreshToken);
        if (payload.tokenType() != JwtTokenType.REFRESH) {
            throw new CustomException(AuthErrorCode.INVALID_TOKEN);
        }

        String storedRefreshToken = tokenStore.getRefreshToken(payload.userId());
        if (storedRefreshToken == null || !storedRefreshToken.equals(refreshToken)) {
            throw new CustomException(AuthErrorCode.REFRESH_TOKEN_NOT_FOUND);
        }

        UserVO user = userService.getById(payload.userId());
        JwtTokenPair newTokens = jwtTokenProvider.generateTokenPair(user.getId(), user.getNickname(), user.getUserType());
        tokenStore.saveRefreshToken(user.getId(), newTokens.refreshToken(), jwtProperties.refreshTokenValiditySeconds());

        long remainingSeconds = Duration.between(Instant.now(), payload.expiresAt()).toSeconds();
        if (remainingSeconds > 0) {
            tokenStore.blacklistToken(payload.tokenId(), remainingSeconds);
        }

        return TokenResponse.of(newTokens.accessToken(), newTokens.refreshToken());
    }

    public UserResponse me(AuthPrincipal principal) {
        if (principal == null) {
            throw new CustomException(AuthErrorCode.INVALID_TOKEN);
        }
        UserVO user = userService.getById(principal.getUserId());
        return UserResponse.from(user);
    }

    public KakaoLoginUrlResponse getKakaoLoginUrl() {
        String redirect = URLEncoder.encode(kakaoProperties.redirectUri(), StandardCharsets.UTF_8);
        String url = "https://kauth.kakao.com/oauth/authorize"
                + "?client_id=" + kakaoProperties.clientId()
                + "&redirect_uri=" + redirect
                + "&response_type=code";
        return KakaoLoginUrlResponse.of(url);
    }
}
