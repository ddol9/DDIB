package com.a406.ddib.domain.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record GuestLoginRequest(
                @NotBlank @Size(min = 2, max = 20) String nickname) {
}
