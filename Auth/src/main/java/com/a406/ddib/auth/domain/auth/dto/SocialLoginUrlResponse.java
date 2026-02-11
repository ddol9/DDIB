package com.a406.ddib.auth.domain.auth.dto;

public record SocialLoginUrlResponse(String url) {
    public static SocialLoginUrlResponse of(String url) {
        return new SocialLoginUrlResponse(url);
    }
}
