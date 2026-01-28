package com.a406.ddib.auth.global.config;

import java.util.List;

import com.a406.ddib.auth.global.config.properties.JwtProperties;
import com.a406.ddib.auth.global.interceptor.TraceIdInterceptor;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import com.a406.ddib.auth.global.resolver.AuthArgumentResolver;

import lombok.RequiredArgsConstructor;

@Configuration
@EnableConfigurationProperties({JwtProperties.class})
@RequiredArgsConstructor
public class WebMvcConfig implements WebMvcConfigurer {

    private final AuthArgumentResolver authArgumentResolver;
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new TraceIdInterceptor());
    }
    @Override
    public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
        resolvers.add(authArgumentResolver);
    }
}
