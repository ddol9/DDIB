package com.a406.ddib.auth.domain.auth.docs;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestBody;

import com.a406.ddib.auth.domain.auth.dto.UserResponse;
import com.a406.ddib.auth.domain.auth.dto.UserUpdateRequest;
import com.a406.ddib.auth.global.docs.annotation.ApiDoc;
import com.a406.ddib.auth.global.security.AuthPrincipal;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

@Tag(name = "User", description = "회원 관련 API")
@SecurityRequirement(name = "userJWT")
public interface UserApiDocs {

    @Operation(summary = "내 정보 조회", description = "현재 로그인한 사용자의 정보를 조회합니다.")
    @ApiDoc(summary = "내 정보 조회", description = "현재 로그인한 사용자의 정보를 조회합니다.", responseSchema = UserResponse.class)
    UserResponse me(AuthPrincipal principal);

    @Operation(summary = "내 정보 수정", description = "현재 로그인한 사용자의 닉네임을 수정합니다.")
    @ApiDoc(summary = "내 정보 수정", description = "현재 로그인한 사용자의 닉네임을 수정합니다.", responseSchema = UserResponse.class)
    UserResponse update(AuthPrincipal principal, @RequestBody UserUpdateRequest request);

    @Operation(summary = "회원 탈퇴", description = "현재 로그인한 사용자를 탈퇴 처리합니다.")
    @ApiDoc(summary = "회원 탈퇴", description = "현재 로그인한 사용자를 탈퇴 처리합니다.", successStatus = "204")
    ResponseEntity<Void> withdraw(AuthPrincipal principal);
}
