package com.a406.ddib.auth.global.config;

import com.a406.ddib.auth.global.config.properties.JwtProperties;
import com.a406.ddib.auth.global.config.properties.RedisKeyProperties;
import com.a406.ddib.auth.global.jwt.JwtTokenProvider;
import com.a406.ddib.auth.global.security.JwtAuthenticationFilter;
import com.a406.ddib.auth.global.token.TokenStore;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.http.HttpStatus;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
@EnableConfigurationProperties({JwtProperties.class, RedisKeyProperties.class})
public class SecurityConfig {

    private final JwtTokenProvider jwtTokenProvider;
    private final TokenStore tokenStore;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        AuthenticationEntryPoint unauthorizedEntryPoint = (request, response, authException) -> {
            response.setStatus(HttpStatus.UNAUTHORIZED.value());
            response.setContentType("application/json");
            response.getWriter().write("""
                    {
                      "statusCode": 401,
                      "errorCode": "C1002",
                      "message": "인증이 필요합니다.",
                      "path": "%s"
                    }
                    """.formatted(request.getRequestURI()));
        };

        http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(ex -> ex.authenticationEntryPoint(unauthorizedEntryPoint))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.GET, "/api/v1/auth/login/kakao").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/auth/login/kakao/url").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/login/guest").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/refresh").permitAll()
                        .requestMatchers(
                                "/swagger-ui.html",
                                "/swagger-ui/**",
                                "/v3/api-docs/**"
                        ).permitAll()
                        .requestMatchers("/actuator/**").permitAll()
                        .anyRequest().authenticated()
                )
                .httpBasic(httpBasic -> httpBasic.disable())
                .formLogin(form -> form.disable())
                .logout(logout -> logout.disable())
                .requestCache(cache -> cache.disable())
                .securityContext(context -> context.requireExplicitSave(false))
                .addFilterBefore(new JwtAuthenticationFilter(jwtTokenProvider, tokenStore),
                        UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }
}
