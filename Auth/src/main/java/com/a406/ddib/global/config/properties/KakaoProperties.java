package com.a406.ddib.global.config.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "kakao")
public record KakaoProperties(
                String clientId,
                String clientSecret,
                String redirectUri) {
}
