package com.a406.ddib.domain.auth.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.a406.ddib.domain.auth.dto.GuestLoginRequest;
import com.a406.ddib.domain.auth.dto.KakaoLoginUrlResponse;
import com.a406.ddib.domain.auth.dto.LoginResponse;
import com.a406.ddib.domain.auth.dto.TokenRefreshRequest;
import com.a406.ddib.domain.auth.dto.TokenResponse;
import com.a406.ddib.domain.auth.dto.UserResponse;
import com.a406.ddib.domain.auth.service.AuthService;
import com.a406.ddib.global.security.AuthPrincipal;

@RestController
@RequestMapping("/user")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @GetMapping("/login/kakao")
    public LoginResponse loginKakao(@RequestParam("code") String code) {
        return authService.loginWithKakao(code);
    }

    @GetMapping("/login/kakao/url")
    public KakaoLoginUrlResponse kakaoLoginUrl() {
        return authService.getKakaoLoginUrl();
    }

    @PostMapping("/login/guest")
    public LoginResponse loginGuest(@Valid @RequestBody GuestLoginRequest request) {
        return authService.loginAsGuest(request.nickname());
    }

    @PostMapping("/refresh")
    public TokenResponse refresh(@Valid @RequestBody TokenRefreshRequest request) {
        return authService.refresh(request.refreshToken());
    }

    @GetMapping("/me")
    public UserResponse me(@AuthenticationPrincipal AuthPrincipal principal) {
        return authService.me(principal);
    }
}
