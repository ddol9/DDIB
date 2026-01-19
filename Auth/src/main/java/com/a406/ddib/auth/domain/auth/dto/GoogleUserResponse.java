package com.a406.ddib.auth.domain.auth.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record GoogleUserResponse(
        @JsonProperty("usb")
        String sub,
        @JsonProperty("name")
        String name,
        @JsonProperty("email")
        String email
) {
//    public record GoogleAccount(
//            String email,
//            Profile profile
//    ) {
//    }
//
//    public record Profile(
//            String nickname
//    ) {
//    }
}
