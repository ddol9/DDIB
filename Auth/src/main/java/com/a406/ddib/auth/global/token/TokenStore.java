package com.a406.ddib.auth.global.token;

import com.a406.ddib.auth.global.config.properties.RedisKeyProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
@RequiredArgsConstructor
public class TokenStore {

    private final RedisTemplate<String, String> redisTemplate;
    private final RedisKeyProperties redisKeyProperties;

    public void saveRefreshToken(Long userId, String refreshToken, long ttlSeconds) {
        redisTemplate.opsForValue().set(refreshKey(userId), refreshToken, Duration.ofSeconds(ttlSeconds));
    }

    public String getRefreshToken(Long userId) {
        return redisTemplate.opsForValue().get(refreshKey(userId));
    }

    public void deleteRefreshToken(Long userId) {
        redisTemplate.delete(refreshKey(userId));
    }

    public void blacklistToken(String tokenId, long ttlSeconds) {
        redisTemplate.opsForValue().set(blacklistKey(tokenId), "1", Duration.ofSeconds(ttlSeconds));
    }

    public boolean isBlacklisted(String tokenId) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(blacklistKey(tokenId)));
    }

    private String refreshKey(Long userId) {
        return redisKeyProperties.refresh().replace("{userId}", String.valueOf(userId));
    }

    private String blacklistKey(String tokenId) {
        return redisKeyProperties.blacklist().replace("{tokenId}", tokenId);
    }
}
