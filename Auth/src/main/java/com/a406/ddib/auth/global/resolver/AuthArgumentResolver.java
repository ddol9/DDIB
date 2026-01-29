package com.a406.ddib.auth.global.resolver;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

import org.springframework.core.MethodParameter;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

import com.a406.ddib.auth.global.annotation.UserId;
import com.a406.ddib.auth.global.annotation.UserName;
import com.a406.ddib.auth.global.annotation.UserRole;
import com.a406.ddib.auth.global.enums.Role;
import com.a406.ddib.auth.global.exception.CommonErrorCode;
import com.a406.ddib.auth.global.exception.CustomException;

import jakarta.servlet.http.HttpServletRequest;

@Component
public class AuthArgumentResolver implements HandlerMethodArgumentResolver {

    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return (parameter.hasParameterAnnotation(UserId.class) && parameter.getParameterType().equals(Long.class)) ||
               (parameter.hasParameterAnnotation(UserRole.class) && parameter.getParameterType().equals(Role.class)) ||
               (parameter.hasParameterAnnotation(UserName.class) && parameter.getParameterType().equals(String.class));
    }

    @Override
    public Object resolveArgument(MethodParameter parameter, ModelAndViewContainer mavContainer,
            NativeWebRequest webRequest, WebDataBinderFactory binderFactory) throws Exception {
        
        HttpServletRequest request = (HttpServletRequest) webRequest.getNativeRequest();

        if (parameter.hasParameterAnnotation(UserId.class)) {
            return resolveUserId(request);
        } else if (parameter.hasParameterAnnotation(UserRole.class)) {
            return resolveUserRole(request);
        } else if (parameter.hasParameterAnnotation(UserName.class)) {
            return resolveUserName(request);
        }

        return null;
    }

    private Long resolveUserId(HttpServletRequest request) {
        String userId = request.getHeader("X-User-Id");
        if (userId == null || userId.trim().isEmpty()) {
            return null;
        }
        try {
            return Long.parseLong(userId);
        } catch (NumberFormatException e) {
            throw new CustomException(CommonErrorCode.UNAUTHORIZED);
        }
    }

    private Role resolveUserRole(HttpServletRequest request) {
        String roleHeader = request.getHeader("X-User-Role");
        if (roleHeader == null || roleHeader.trim().isEmpty()) {
            return null;
        }
        try {
            return Role.valueOf(roleHeader);
        } catch (IllegalArgumentException e) {
            throw new CustomException(CommonErrorCode.UNAUTHORIZED);
        }
    }

    private String resolveUserName(HttpServletRequest request) {
        String nameHeader = request.getHeader("X-User-Name");
        if (nameHeader == null) {
            return null;
        }
        return URLDecoder.decode(nameHeader, StandardCharsets.UTF_8);
    }
}
