package com.a406.ddib.swap.global.util;

import com.a406.ddib.swap.global.exception.CommonErrorCode;
import com.a406.ddib.swap.global.exception.CustomException;
import java.security.Principal;
import java.util.Arrays;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

@Component
// 지금 요청을 보낸 사람이 누군지 판단
public class CurrentUserIdResolver {

    private final Environment environment;

    public CurrentUserIdResolver(Environment environment) {
        this.environment = environment;
    }

    public Long resolve(Principal principal, String headerUserId) {
        if (principal != null) {
            return parseUserId(principal.getName());
        }

        if (!isHeaderAllowed()) {
            throw new CustomException(CommonErrorCode.FORBIDDEN);
        }

        if (headerUserId == null || headerUserId.isBlank()) {
            throw new CustomException(CommonErrorCode.INVALID_REQUEST);
        }

        return parseUserId(headerUserId);
    }

    private boolean isHeaderAllowed() {
        return Arrays.stream(environment.getActiveProfiles())
                .anyMatch(profile -> profile.equalsIgnoreCase("local") || profile.equalsIgnoreCase("dev"));
    }

    private Long parseUserId(String value) {
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException ex) {
            throw new CustomException(CommonErrorCode.INVALID_REQUEST);
        }
    }
}
