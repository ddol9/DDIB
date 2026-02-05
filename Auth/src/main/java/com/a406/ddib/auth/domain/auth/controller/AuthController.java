package com.a406.ddib.auth.domain.auth.controller;

import com.a406.ddib.auth.domain.auth.dto.SocialLoginUrlResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.a406.ddib.auth.domain.auth.docs.AuthApiDocs;
import com.a406.ddib.auth.domain.auth.dto.LoginResponse;
import com.a406.ddib.auth.domain.auth.dto.TokenRefreshRequest;
import com.a406.ddib.auth.domain.auth.dto.TokenResponse;
import com.a406.ddib.auth.domain.auth.service.AuthService;
import com.a406.ddib.auth.global.annotation.UserId;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController implements AuthApiDocs {

    private final AuthService authService;


    @Override
    @PostMapping("/login/{provider}")
    public LoginResponse login(@PathVariable("provider") String provider, @RequestParam("code") String code) {
        return authService.loginWithProvider(provider, code);
    }

    @Override
    @GetMapping("/login/{provider}/url")
    public ResponseEntity<SocialLoginUrlResponse> loginUrl(@PathVariable("provider") String provider) {
        String url = authService.getLoginUrl(provider);
        return ResponseEntity.ok(SocialLoginUrlResponse.of(url));
    }

    @Override
    @PostMapping("/refresh")
    public TokenResponse refresh(@Validated @RequestBody TokenRefreshRequest request) {
        return authService.refresh(request.refreshToken());
    }

    @Override
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@UserId Long userId) {
        authService.logout(userId);
        return ResponseEntity.ok().build();
    }
}
