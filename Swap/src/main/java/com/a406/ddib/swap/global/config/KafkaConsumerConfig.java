package com.a406.ddib.swap.global.config;

import com.a406.ddib.swap.domain.event.dto.TicketRefundedEvent;
import java.util.HashMap;
import java.util.Map;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.support.serializer.ErrorHandlingDeserializer;
import org.springframework.kafka.support.serializer.JsonDeserializer;

@Configuration
public class KafkaConsumerConfig {

    @Value("${spring.kafka.bootstrap-servers}")
    private String bootstrapServers;

    @Value("${spring.kafka.listener.auto-startup:true}")
    private boolean autoStartup;

    @Bean
    public ConsumerFactory<String, TicketRefundedEvent> ticketRefundedConsumerFactory() {
        Map<String, Object> props = baseConsumerProps();
        JsonDeserializer<TicketRefundedEvent> jsonDeserializer =
                new JsonDeserializer<>(TicketRefundedEvent.class, false);
        jsonDeserializer.addTrustedPackages("com.a406.ddib.swap.domain.event.dto");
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
