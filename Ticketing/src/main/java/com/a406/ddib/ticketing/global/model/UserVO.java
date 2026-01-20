package com.a406.ddib.ticketing.global.model;

import com.a406.ddib.ticketing.domain.queue.model.entity.User;
import com.a406.ddib.ticketing.domain.seat.model.enums.SeatType;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class UserVO {
    String userId;
    String phoneNumber;
    String name;
    SeatType role;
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
