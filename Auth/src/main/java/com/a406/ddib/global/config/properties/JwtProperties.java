package com.a406.ddib.global.config.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "jwt")
public record JwtProperties(
                String secret,
                long accessTokenValiditySeconds,
                long refreshTokenValiditySeconds) {
}
