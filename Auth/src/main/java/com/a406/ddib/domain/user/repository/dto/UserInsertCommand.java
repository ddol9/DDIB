package com.a406.ddib.domain.user.repository.dto;

import com.a406.ddib.domain.user.vo.UserType;

import lombok.Builder;
import lombok.Getter;

@Getter
public class UserInsertCommand {
    private final String kakaoId;
    private final String nickname;
    private final UserType userType;

    @Builder
    public UserInsertCommand(String kakaoId, String nickname, UserType userType) {
        this.kakaoId = kakaoId;
        this.nickname = nickname;
        this.userType = userType;
    }
}
