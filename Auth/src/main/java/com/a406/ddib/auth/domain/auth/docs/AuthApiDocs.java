package com.a406.ddib.auth.domain.auth.docs;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;

import com.a406.ddib.auth.domain.auth.dto.LoginResponse;
import com.a406.ddib.auth.domain.auth.dto.TokenRefreshRequest;
import com.a406.ddib.auth.domain.auth.dto.TokenResponse;
import com.a406.ddib.auth.global.docs.annotation.ApiDoc;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@Tag(name = "Auth", description = "인증 관련 API")
public interface AuthApiDocs {

    @Operation(summary = "소셜 로그인", description = "소셜 제공자(provider)와 인증 코드(code)를 이용해 로그인합니다.")
    @ApiDoc(summary = "소셜 로그인", description = "소셜 제공자(provider)와 인증 코드(code)를 이용해 로그인합니다.", responseSchema = LoginResponse.class)
    LoginResponse login(@PathVariable("provider") String provider, @RequestParam("code") String code);

    @Operation(summary = "소셜 로그인 페이지 URL", description = "소셜 로그인 페이지로 리다이렉트하기 위한 URL을 반환하거나 리다이렉트합니다.")
    @ApiDoc(summary = "소셜 로그인 페이지 URL", description = "소셜 로그인 페이지로 리다이렉트하기 위한 URL을 반환하거나 리다이렉트합니다.", responseSchema = Void.class)
    ResponseEntity<Void> loginUrl(@PathVariable("provider") String provider);

    @Operation(summary = "토큰 갱신", description = "Refresh Token을 이용해 Access Token을 갱신합니다.")
    @ApiDoc(summary = "토큰 갱신", description = "Refresh Token을 이용해 Access Token을 갱신합니다.", responseSchema = TokenResponse.class)
    TokenResponse refresh(@RequestBody TokenRefreshRequest request);

    @Operation(summary = "로그아웃", description = "Access Token을 블랙리스트에 등록하고 Refresh Token을 제거하여 로그아웃 처리합니다.")
    @ApiDoc(summary = "로그아웃", description = "Access Token을 블랙리스트에 등록하고 Refresh Token을 제거하여 로그아웃 처리합니다.", responseSchema = Void.class)
    ResponseEntity<Void> logout(@RequestHeader(value = "Authorization") String bearerToken);
}
