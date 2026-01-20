package com.a406.ddib.auth.domain.auth.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record KakaoUserResponse(
        @JsonProperty("id")
        String userId,
        @JsonProperty("kakao_account")
        KakaoAccount kakaoAccount
) {
    public record KakaoAccount(
//            String email,
//            String name,
            Profile profile
    ) {
    }

    public record Profile(
            String nickname
    ) {
    }
}
