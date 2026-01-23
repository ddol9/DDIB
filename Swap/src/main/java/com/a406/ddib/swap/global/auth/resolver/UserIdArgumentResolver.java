package com.a406.ddib.swap.global.auth.resolver;

import com.a406.ddib.swap.global.auth.annotation.UserId;
import com.a406.ddib.swap.global.exception.CommonErrorCode;
import com.a406.ddib.swap.global.exception.CustomException;
import java.security.Principal;
import java.util.Arrays;
import org.springframework.core.MethodParameter;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

@Component
public class UserIdArgumentResolver implements HandlerMethodArgumentResolver {

    private static final String USER_ID_HEADER = "X-User-Id";

    private final Environment environment;

    public UserIdArgumentResolver(Environment environment) {
        this.environment = environment;
    }

    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return parameter.hasParameterAnnotation(UserId.class)
                && Long.class.isAssignableFrom(parameter.getParameterType());
    }

    @Override
    public Object resolveArgument(
            MethodParameter parameter,
            ModelAndViewContainer mavContainer,
            NativeWebRequest webRequest,
            WebDataBinderFactory binderFactory
    ) {
        Principal principal = webRequest.getUserPrincipal();
        if (principal != null) {
            return parseUserId(principal.getName());
        }

        if (!isHeaderAllowed()) {
            throw new CustomException(CommonErrorCode.FORBIDDEN);
        }

        String headerUserId = webRequest.getHeader(USER_ID_HEADER);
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
