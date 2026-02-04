package com.a406.ddib.reservation.global.config;

import com.a406.ddib.reservation.domain.event.dto.TicketIssuedEvent;
import com.a406.ddib.reservation.domain.event.dto.TicketRefundedEvent;
import com.a406.ddib.reservation.domain.event.dto.TicketSwappedReservationEvent;
import java.util.HashMap;
import java.util.Map;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.support.serializer.ErrorHandlingDeserializer;
import org.springframework.kafka.support.serializer.JsonDeserializer;
import org.springframework.beans.factory.annotation.Value;

@Configuration
public class KafkaConsumerConfig {

    @Value("${spring.kafka.bootstrap-servers}")
    private String bootstrapServers;

    @Value("${spring.kafka.listener.auto-startup:true}")
    private boolean autoStartup;

    // JSON 역직렬화 설정 (deprecated 경고 뜨지만 동작은 문제 없음)
    @Bean
    public ConsumerFactory<String, TicketSwappedReservationEvent> ticketSwappedConsumerFactory() {
        Map<String, Object> props = baseConsumerProps();
        JsonDeserializer<TicketSwappedReservationEvent> jsonDeserializer =
                new JsonDeserializer<>(TicketSwappedReservationEvent.class, false);
        jsonDeserializer.addTrustedPackages("com.a406.ddib.reservation.domain.event.dto");
        return new DefaultKafkaConsumerFactory<>(
                props,
                new StringDeserializer(),
                new ErrorHandlingDeserializer<>(jsonDeserializer)
        );
    }

    // TicketIssuedEvent 전용 팩토리 설정
    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, TicketSwappedReservationEvent>
            ticketSwappedKafkaListenerContainerFactory() {
        ConcurrentKafkaListenerContainerFactory<String, TicketSwappedReservationEvent> factory =
                new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(ticketSwappedConsumerFactory());
        factory.setAutoStartup(autoStartup);
        return factory;
    }

    @Bean
    public ConsumerFactory<String, TicketIssuedEvent> ticketIssuedConsumerFactory() {
        Map<String, Object> props = baseConsumerProps();
        JsonDeserializer<TicketIssuedEvent> jsonDeserializer =
                new JsonDeserializer<>(TicketIssuedEvent.class, false);
        jsonDeserializer.addTrustedPackages("com.a406.ddib.reservation.domain.event.dto");
        return new DefaultKafkaConsumerFactory<>(
                props,
                new StringDeserializer(),
                new ErrorHandlingDeserializer<>(jsonDeserializer)
        );
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, TicketIssuedEvent>
            ticketIssuedKafkaListenerContainerFactory() {
        ConcurrentKafkaListenerContainerFactory<String, TicketIssuedEvent> factory =
                new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(ticketIssuedConsumerFactory());
        factory.setAutoStartup(autoStartup);
        return factory;
    }

    @Bean
    public ConsumerFactory<String, TicketRefundedEvent> ticketRefundedConsumerFactory() {
        Map<String, Object> props = baseConsumerProps();
        JsonDeserializer<TicketRefundedEvent> jsonDeserializer =
                new JsonDeserializer<>(TicketRefundedEvent.class, false);
        jsonDeserializer.addTrustedPackages("com.a406.ddib.reservation.domain.event.dto");
        return new DefaultKafkaConsumerFactory<>(
                props,
                new StringDeserializer(),
                new ErrorHandlingDeserializer<>(jsonDeserializer)
        );
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, TicketRefundedEvent>
            ticketRefundedKafkaListenerContainerFactory() {
        ConcurrentKafkaListenerContainerFactory<String, TicketRefundedEvent> factory =
                new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(ticketRefundedConsumerFactory());
        factory.setAutoStartup(autoStartup);
        return factory;
    }

    private Map<String, Object> baseConsumerProps() {
        Map<String, Object> props = new HashMap<>();
        props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        return props;
    }
}
