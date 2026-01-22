package com.a406.ddib.auth.domain.auth.dto;

import com.a406.ddib.auth.global.enums.Role;
import com.a406.ddib.auth.global.model.UserVO;

public record UserResponse(
        String userId,
        String nickname,
        Role role
) {
    public static UserResponse from(UserVO user) {
        return new UserResponse(user.getUserId(), user.getName(), user.getRole());
    }
}
