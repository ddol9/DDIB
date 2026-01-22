package com.a406.ddib.gateway.global.jwt;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "jwt")
public class JwtProperties {
	private String secret;
	private long accessTokenValiditySeconds;
	private long refreshTokenValiditySeconds;
	private String issuer = "gateway";
	private String audience = "api";
	private long clockSkewSeconds = 60;
}
