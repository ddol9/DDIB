package com.a406.ddib.auth.domain.auth.controller;

import org.springframework.http.ResponseEntity;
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
import com.a406.ddib.auth.global.annotation.UserId;
import com.a406.ddib.auth.global.model.UserVO;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController implements UserApiDocs {

    private final UserService userService;

    @GetMapping("/me")
    public UserResponse me(@UserId String userId) {
        UserVO user = userService.getByUserId(userId);
        return UserResponse.from(user);
    }

    @Override
    @PatchMapping("/me")
    public UserResponse update(@UserId String userId, @RequestBody UserUpdateRequest request) {
        UserVO user = userService.updateUser(userId, request.nickname());
        return UserResponse.from(user);
    }

    @Override
    @DeleteMapping("/me")
    public ResponseEntity<Void> withdraw(@UserId String userId) {
        userService.deleteUser(userId);
        return ResponseEntity.noContent().build();
    }
}
