package com.a406.ddib.auth.global.model;

import com.a406.ddib.auth.domain.auth.entity.User;
import com.a406.ddib.auth.global.enums.Role;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.Date;

@Getter
@Builder
public class UserVO {
    String userId;
    String email;
    String phoneNumber;
    String name;
    Role role;
    LocalDateTime createdAt;

    public static UserVO from(User user) {
        if (user == null) return null;

        return UserVO.builder()
                .userId(user.getUserId())
                .email(user.getEmail())
                .phoneNumber(user.getPhoneNumber())
                .name(user.getName())
                .role(user.getRole())
                .createdAt(user.getCreatedAt())
                .build();
    }
}
