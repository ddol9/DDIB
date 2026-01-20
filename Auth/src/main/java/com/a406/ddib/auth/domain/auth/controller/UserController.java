package com.a406.ddib.auth.domain.auth.controller;

import com.a406.ddib.auth.domain.auth.dto.UserResponse;
import com.a406.ddib.auth.domain.auth.dto.UserUpdateRequest;
import com.a406.ddib.auth.domain.auth.service.UserService;
import com.a406.ddib.auth.global.model.UserVO;
import com.a406.ddib.auth.global.security.AuthPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping("/me")
    public UserResponse me(@AuthenticationPrincipal AuthPrincipal principal) {
        UserVO user = userService.getByUserId(principal.getUserId());
        return UserResponse.from(user);
    }

    @PatchMapping("/me")
    public UserResponse update(@AuthenticationPrincipal AuthPrincipal principal, @RequestBody UserUpdateRequest request) {
        UserVO user = userService.updateUser(principal.getUserId(), request.nickname());
        return UserResponse.from(user);
    }

    @DeleteMapping("/me")
    public ResponseEntity<Void> withdraw(@AuthenticationPrincipal AuthPrincipal principal) {
        userService.deleteUser(principal.getUserId());
        return ResponseEntity.noContent().build();
    }
}
