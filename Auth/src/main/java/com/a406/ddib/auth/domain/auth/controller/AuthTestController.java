package com.a406.ddib.auth.domain.auth.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.a406.ddib.auth.domain.auth.dto.LoginResponse;
import com.a406.ddib.auth.domain.auth.service.AuthTestService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@Tag(name = "Auth Test", description = "테스트용 인증 API")
@RestController
@RequestMapping("/api/auth/test")
@RequiredArgsConstructor
public class AuthTestController {

    private final AuthTestService authTestService;

    @Operation(summary = "더미 유저 10명 생성", description = "DB에 테스트용 더미 유저 10명을 생성하고 생성된 유저 ID 리스트를 반환합니다.")
    @PostMapping("/dummy-users")
    public ResponseEntity<List<Long>> createDummyUsers() {
        return ResponseEntity.ok(authTestService.createDummyUsers());
    }

    @Operation(summary = "테스트 로그인", description = "userId를 입력받아 강제 로그인 처리 후 토큰을 발급합니다.")
    @PostMapping("/login")
    public ResponseEntity<LoginResponse> testLogin(@RequestParam("userId") Long userId) {
        return ResponseEntity.ok(authTestService.loginTestUser(userId));
    }
}
