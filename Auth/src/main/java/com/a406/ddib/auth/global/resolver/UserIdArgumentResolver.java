package com.a406.ddib.auth.global.resolver;

import org.springframework.core.MethodParameter;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

import com.a406.ddib.auth.global.annotation.UserId;
import com.a406.ddib.auth.global.exception.CustomException;
import com.a406.ddib.auth.global.exception.ErrorCode;

import jakarta.servlet.http.HttpServletRequest;

@Component
public class UserIdArgumentResolver implements HandlerMethodArgumentResolver {

    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return parameter.hasParameterAnnotation(UserId.class) && 
               parameter.getParameterType().equals(Long.class);
    }

    @Override
    public Object resolveArgument(MethodParameter parameter, ModelAndViewContainer mavContainer,
            NativeWebRequest webRequest, WebDataBinderFactory binderFactory) throws Exception {
        
        HttpServletRequest request = (HttpServletRequest) webRequest.getNativeRequest();
        String userId = request.getHeader("X-User-Id");

        if (userId == null || userId.trim().isEmpty()) {
            throw new CustomException(ErrorCode.UNAUTHORIZED_REQUEST);
        }

        try {
            return Long.parseLong(userId);
        } catch (NumberFormatException e) {
            throw new CustomException(ErrorCode.UNAUTHORIZED_REQUEST);
        }
    }
}
