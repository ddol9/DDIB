package com.a406.ddib.domain.auth.dto;

import com.a406.ddib.domain.user.vo.UserVO;

public record UserResponse(
        Long id,
        String nickname,
        String userType
) {

    
    public static UserResponse from(UserVO user) {
        return new UserResponse(user.getId(), user.getNickname(), user.getUserType().name());
    }
}
