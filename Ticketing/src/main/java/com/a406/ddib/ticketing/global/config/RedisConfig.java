package com.a406.ddib.ticketing.global.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.ReactiveRedisConnectionFactory;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.listener.PatternTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.StringRedisSerializer;

import com.a406.ddib.ticketing.global.config.properties.RedisKeyProperties;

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

    /**
     * 비동기/논블로킹 Redis 작업을 위한 ReactiveRedisTemplate 설정.
     * WebFlux 기반의 대기열 로직에서 높은 동시성을 처리하기 위해 주로 사용됩니다. (ZSet, Value 연산 등)
     */
    @Bean
    public ReactiveRedisTemplate<String, String> reactiveRedisTemplate(ReactiveRedisConnectionFactory connectionFactory) {
        RedisSerializationContext<String, String> serializationContext = RedisSerializationContext
                .<String, String>newSerializationContext(new StringRedisSerializer())
                .hashKey(new StringRedisSerializer())
                .hashValue(new StringRedisSerializer())
                .build();
        return new ReactiveRedisTemplate<>(connectionFactory, serializationContext);
    }

    /**
     * Redis Keyspace Notification을 청취하기 위한 컨테이너 설정.
     * 대기열 시스템에서 토큰의 만료(__keyevent@*__:expired) 또는 삭제(__keyevent@*__:del) 이벤트를 감지하여
     * 실시간으로 대기 중인 사용자를 활성 상태로 전환(Replenish)하는 트리거 역할을 합니다.
     */
    @Bean
    public RedisMessageListenerContainer redisMessageListenerContainer(RedisConnectionFactory connectionFactory, com.a406.ddib.ticketing.domain.queue.listener.QueueEventListener queueEventListener) {
        RedisMessageListenerContainer container = new RedisMessageListenerContainer();
        container.setConnectionFactory(connectionFactory);
        container.addMessageListener(queueEventListener, new PatternTopic("__keyevent@*__:expired"));
        container.addMessageListener(queueEventListener, new PatternTopic("__keyevent@*__:del"));
        return container;
    }
}
