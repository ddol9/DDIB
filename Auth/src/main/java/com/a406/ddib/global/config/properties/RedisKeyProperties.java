package com.a406.ddib.global.config.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "redis-key")
public record RedisKeyProperties(
                String refresh,
                String blacklist,
                String guest) {
}
