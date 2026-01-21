package com.a406.ddib.auth.global.config;

import java.util.List;

import com.a406.ddib.auth.global.config.properties.JwtProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import com.a406.ddib.auth.global.resolver.UserIdArgumentResolver;

import lombok.RequiredArgsConstructor;

@Configuration
@EnableConfigurationProperties({JwtProperties.class})
@RequiredArgsConstructor
public class WebMvcConfig implements WebMvcConfigurer {

    private final UserIdArgumentResolver userIdArgumentResolver;

    @Override
    public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
        resolvers.add(userIdArgumentResolver);
    }
}
