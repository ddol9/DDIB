package com.a406.ddib.domain.auth.client.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record KakaoTokenResponse(
                @JsonProperty("access_token") String accessToken,
                @JsonProperty("token_type") String tokenType,
                @JsonProperty("refresh_token") String refreshToken,
                @JsonProperty("expires_in") Long expiresIn) {
}
