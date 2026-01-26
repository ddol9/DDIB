package com.a406.ddib.queue.global.config.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "spring.data.redis")
public record RedisKeyProperties(
        String refresh,
        String blacklist
) {
}
