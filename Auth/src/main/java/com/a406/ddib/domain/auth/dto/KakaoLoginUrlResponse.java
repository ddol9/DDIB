package com.a406.ddib.domain.auth.dto;

public record KakaoLoginUrlResponse(String url) {

    public static KakaoLoginUrlResponse of(String url) {
        return new KakaoLoginUrlResponse(url);
    }
}
