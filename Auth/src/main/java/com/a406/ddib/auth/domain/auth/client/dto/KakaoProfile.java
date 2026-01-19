package com.a406.ddib.auth.domain.auth.client.dto;

public record KakaoProfile(
        String kakaoId,
        String nickname,
        String email
) {
}
