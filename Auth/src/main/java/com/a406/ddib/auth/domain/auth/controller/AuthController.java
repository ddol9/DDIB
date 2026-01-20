package com.a406.ddib.auth.domain.auth.controller;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.a406.ddib.auth.domain.auth.dto.LoginResponse;
import com.a406.ddib.auth.domain.auth.dto.TokenRefreshRequest;
import com.a406.ddib.auth.domain.auth.dto.TokenResponse;
import com.a406.ddib.auth.domain.auth.dto.UserResponse;
import com.a406.ddib.auth.domain.auth.service.AuthService;
import com.a406.ddib.auth.global.security.AuthPrincipal;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    /**
     * 소셜 로그인 및 회원가입을 처리한다.
     * @param provider 소셜 제공자 (kakao, google)
     * @param code 카카오/구글로부터 발급받은 인증 코드
     * @return 발급된 Access Token 및 Refresh Token
     */
    @GetMapping("/login/{provider}")
    public LoginResponse login(@PathVariable("provider") String provider, @RequestParam("code") String code) {
        return authService.loginWithProvider(provider, code);
    }

    @GetMapping("/login/{provider}/url")
    public ResponseEntity<Void> loginUrl(@PathVariable("provider") String provider) {
        String url = authService.getLoginUrl(provider);
        return ResponseEntity.status(HttpStatus.FOUND)
                .header(HttpHeaders.LOCATION, url)
                .build();
    }

    @PostMapping("/refresh")
    public TokenResponse refresh(@Validated @RequestBody TokenRefreshRequest request) {
        return authService.refresh(request.refreshToken());
    }

    @GetMapping("/me")
    public UserResponse me(@AuthenticationPrincipal AuthPrincipal principal) {
        return authService.me(principal);
    }
}
