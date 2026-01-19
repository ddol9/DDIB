package com.a406.ddib.auth.domain.auth.client.dto;

public record GoogleProfile(
        String sub,  // 구글의 유니크 ID
        String name,
        String email
) {
}
