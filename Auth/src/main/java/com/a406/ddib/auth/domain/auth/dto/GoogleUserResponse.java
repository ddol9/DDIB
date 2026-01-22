package com.a406.ddib.auth.domain.auth.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record GoogleUserResponse(
        @JsonProperty("sub")
        String sub,
        @JsonProperty("name")
        String name
) {
}
