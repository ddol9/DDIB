package com.a406.ddib.auth.global.security;

import com.a406.ddib.auth.global.enums.Role;

import java.io.Serial;
import java.io.Serializable;

import lombok.Getter;

@Getter
public class AuthPrincipal implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    private final String userId;
    private final String name;
    private final Role role;

    public AuthPrincipal(String userId, String name, Role role) {
        this.userId = userId;
        this.name = name;
        this.role = role;
    }

    @Override
    public String toString() {
        return "AuthPrincipal{" +
                "userId=" + userId +
                ", name='" + name + '\'' +
                ", role=" + role +
                '}';
    }
}
