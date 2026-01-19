package com.a406.ddib.domain.user.vo;

import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
public class UserVO {
    private final Long id;
    private final String kakaoId;
    private final String nickname;
    private final UserType userType;
    private final LocalDateTime createdAt;

    @Builder
    public UserVO(Long id, String kakaoId, String nickname, UserType userType, LocalDateTime createdAt) {
        this.id = id;
        this.kakaoId = kakaoId;
        this.nickname = nickname;
        this.userType = userType;
        this.createdAt = createdAt;
    }
}
