package com.a406.ddib.realtime.global.config;

import com.a406.ddib.realtime.global.config.properties.RedisBusProperties;
import com.a406.ddib.realtime.global.config.properties.RedisDataProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import lombok.extern.slf4j.Slf4j;
import net.javacrumbs.shedlock.core.LockProvider;
import net.javacrumbs.shedlock.provider.redis.spring.RedisLockProvider;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.connection.RedisPassword;
import org.springframework.data.redis.connection.RedisStandaloneConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceClientConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.connection.RedisConnection;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;

@Slf4j
@Configuration
public class RedisConfig {

    @Bean
    public ObjectMapper objectMapper() {
        ObjectMapper objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());
        objectMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        return objectMapper;
    }

    @Bean
    public GenericJackson2JsonRedisSerializer redisSerializer() {
        return new GenericJackson2JsonRedisSerializer();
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

    @Bean
    @Primary
    public StringRedisTemplate stringRedisTemplate(RedisConnectionFactory connectionFactory) {
        return new StringRedisTemplate(connectionFactory);
    }

    @Bean
    @Primary
    public RedisMessageListenerContainer redisMessageListenerContainer(
            RedisConnectionFactory connectionFactory) {
        RedisMessageListenerContainer container = new RedisMessageListenerContainer();
        container.setConnectionFactory(connectionFactory);
        return container;
    }

    @Bean(name = "redisBusMessageListenerContainer")
    public RedisMessageListenerContainer redisBusMessageListenerContainer(
            @org.springframework.beans.factory.annotation.Qualifier("redisBusConnectionFactory")
            RedisConnectionFactory connectionFactory,
            com.a406.ddib.realtime.domain.seat.event.RedisEventSubscriber redisEventSubscriber) {
        RedisMessageListenerContainer container = new RedisMessageListenerContainer();
        container.setConnectionFactory(connectionFactory);

        // Redis Pub/Sub 리스너 등록 (분산 서버 간 메시지 전파)
        container.addMessageListener(
                redisEventSubscriber,
                new org.springframework.data.redis.listener.ChannelTopic("seat:broadcast")
        );

        return container;
    }

    /**
     * Redis Keyspace Notifications 활성화
     * - E: Keyevent events
     * - x: Expired events
     * Lock TTL 만료 시 SeatLockExpirationListener가 감지하도록 설정
     */
    @Bean
    public InitializingBean enableRedisKeyspaceNotifications(RedisConnectionFactory connectionFactory) {
        return () -> {
            try (RedisConnection connection = connectionFactory.getConnection()) {
                connection.setConfig("notify-keyspace-events", "Ex");
                log.info("Redis Keyspace Notifications enabled: Ex (Expired events)");
            } catch (Exception e) {
                log.error("Failed to enable Redis Keyspace Notifications", e);
            }
        };
    }

    @Bean
    public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory connectionFactory,
                                                       GenericJackson2JsonRedisSerializer redisSerializer) {
        RedisTemplate<String, Object> template = new RedisTemplate<>();
        template.setConnectionFactory(connectionFactory);
        template.setKeySerializer(new StringRedisSerializer());
        template.setValueSerializer(redisSerializer);
        template.setHashKeySerializer(new StringRedisSerializer());
        template.setHashValueSerializer(redisSerializer);
        template.afterPropertiesSet();
        return template;
    }

    /**
     * ShedLock Provider for distributed scheduler locking
     * 분산 환경에서 스케줄러가 중복 실행되지 않도록 보장
     */
    @Bean
    public LockProvider lockProvider(RedisConnectionFactory connectionFactory) {
        return new RedisLockProvider(connectionFactory);
    }
}
