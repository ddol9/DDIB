package com.a406.ddib.auth.domain.auth.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.a406.ddib.auth.domain.auth.docs.UserApiDocs;
import com.a406.ddib.auth.domain.auth.dto.UserResponse;
import com.a406.ddib.auth.domain.auth.dto.UserUpdateRequest;
import com.a406.ddib.auth.domain.auth.service.UserService;
import com.a406.ddib.auth.global.model.UserVO;
import com.a406.ddib.auth.global.security.AuthPrincipal;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController implements UserApiDocs {

    private final UserService userService;

    @Override
    @GetMapping("/me")
    public UserResponse me(@AuthenticationPrincipal AuthPrincipal principal) {
        UserVO user = userService.getByUserId(principal.getUserId());
        return UserResponse.from(user);
    }

    @Override
    @PatchMapping("/me")
    public UserResponse update(@AuthenticationPrincipal AuthPrincipal principal, @RequestBody UserUpdateRequest request) {
        UserVO user = userService.updateUser(principal.getUserId(), request.nickname());
        return UserResponse.from(user);
    }

    @Override
    @DeleteMapping("/me")
    public ResponseEntity<Void> withdraw(@AuthenticationPrincipal AuthPrincipal principal) {
        userService.deleteUser(principal.getUserId());
        return ResponseEntity.noContent().build();
    }
}
