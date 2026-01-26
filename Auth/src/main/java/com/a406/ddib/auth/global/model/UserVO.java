package com.a406.ddib.auth.global.model;

import com.a406.ddib.auth.domain.auth.entity.User;
import com.a406.ddib.auth.global.enums.Role;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class UserVO {
    Long userId;
    String phoneNumber;
    String name;
    Role role;
    LocalDateTime createdAt;

    public static UserVO from(User user) {
        if (user == null) return null;

        return UserVO.builder()
                .userId(user.getUserId())
                .phoneNumber(user.getPhoneNumber())
                .name(user.getName())
                .role(user.getRole())
                .createdAt(user.getCreatedAt())
                .build();
    }
}
