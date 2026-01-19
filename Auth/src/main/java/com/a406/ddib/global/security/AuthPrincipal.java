package com.a406.ddib.global.security;

import java.io.Serial;
import java.io.Serializable;

import com.a406.ddib.domain.user.vo.UserType;

public class AuthPrincipal implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    private final Long userId;
    private final String nickname;
    private final UserType userType;

    public AuthPrincipal(Long userId, String nickname, UserType userType) {
        this.userId = userId;
        this.nickname = nickname;
        this.userType = userType;
    }

    public Long getUserId() {
        return userId;
    }

    public String getNickname() {
        return nickname;
    }

    public UserType getUserType() {
        return userType;
    }

    @Override
    public String toString() {
        return "AuthPrincipal{" +
                "userId=" + userId +
                ", nickname='" + nickname + '\'' +
                ", userType=" + userType +
                '}';
    }
}
