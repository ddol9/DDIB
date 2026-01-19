package com.a406.ddib.auth.domain.auth.controller;


import com.a406.ddib.auth.domain.auth.dto.KakaoLoginUrlResponse;
import com.a406.ddib.auth.domain.auth.dto.TokenRefreshRequest;
import com.a406.ddib.auth.domain.auth.dto.TokenResponse;
import com.a406.ddib.auth.domain.auth.dto.UserResponse;
import com.a406.ddib.auth.domain.auth.service.AuthService;
import com.a406.ddib.auth.global.security.AuthPrincipal;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/user")
@RequiredArgsConstructor
public class UserController {

    private final AuthService authService;

    @GetMapping("/login/kakao/url")
    public KakaoLoginUrlResponse kakaoLoginUrl() {
        return authService.getKakaoLoginUrl();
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
