package com.a406.ddib.ticketing.global.config;

import com.a406.ddib.ticketing.global.config.properties.RedisBusProperties;
import com.a406.ddib.ticketing.global.config.properties.RedisDataProperties;
import com.a406.ddib.ticketing.global.config.properties.RedisKeyProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.connection.RedisPassword;
import org.springframework.data.redis.connection.RedisStandaloneConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceClientConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.serializer.StringRedisSerializer;

@Configuration
@EnableConfigurationProperties(RedisKeyProperties.class)
public class RedisConfig {

    /**
     * 기본 Redis 작업을 위한 동기식 RedisTemplate 설정.
     * 일반적인 Key-Value 저장 및 조회에 사용됩니다.
     */
    @Bean
    public RedisTemplate<String, String> redisTemplate(RedisConnectionFactory connectionFactory) {
        RedisTemplate<String, String> redisTemplate = new RedisTemplate<>();
        redisTemplate.setConnectionFactory(connectionFactory);
        redisTemplate.setKeySerializer(new StringRedisSerializer());
        redisTemplate.setValueSerializer(new StringRedisSerializer());
        redisTemplate.setHashKeySerializer(new StringRedisSerializer());
        redisTemplate.setHashValueSerializer(new StringRedisSerializer());
        return redisTemplate;
    }

    @Bean
    @Primary
    public RedisConnectionFactory redisConnectionFactory(RedisDataProperties properties) {
        RedisStandaloneConfiguration config = new RedisStandaloneConfiguration();
        config.setHostName(properties.getHost());
        config.setPort(properties.getPort());
        config.setDatabase(properties.getDatabase());
        if (properties.getPassword() != null && !properties.getPassword().isBlank()) {
            config.setPassword(RedisPassword.of(properties.getPassword()));
        }

        LettuceClientConfiguration.LettuceClientConfigurationBuilder builder =
                LettuceClientConfiguration.builder();
        if (properties.isSsl()) {
            builder.useSsl();
        }
        if (properties.getTimeout() != null && !properties.getTimeout().isZero()) {
            builder.commandTimeout(properties.getTimeout());
        }

        return new LettuceConnectionFactory(config, builder.build());
    }

    @Bean(name = "redisBusConnectionFactory")
    public RedisConnectionFactory redisBusConnectionFactory(RedisBusProperties properties) {
        RedisStandaloneConfiguration config = new RedisStandaloneConfiguration();
        config.setHostName(properties.getHost());
        config.setPort(properties.getPort());
        config.setDatabase(properties.getDatabase());
        if (properties.getPassword() != null && !properties.getPassword().isBlank()) {
            config.setPassword(RedisPassword.of(properties.getPassword()));
        }

        LettuceConnectionFactory factory = new LettuceConnectionFactory(config);
        if (properties.isSsl()) {
            factory.setUseSsl(true);
        }
        return factory;
    }

    @Bean(name = "redisBusTemplate")
    public StringRedisTemplate redisBusTemplate(
            @org.springframework.beans.factory.annotation.Qualifier("redisBusConnectionFactory")
            RedisConnectionFactory connectionFactory) {
        return new StringRedisTemplate(connectionFactory);
    }
}
