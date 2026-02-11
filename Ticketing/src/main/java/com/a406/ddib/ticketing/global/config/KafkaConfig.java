package com.a406.ddib.ticketing.global.config;

import com.a406.ddib.ticketing.domain.payment.dto.PaymentCanceledEvent;
import com.a406.ddib.ticketing.domain.payment.dto.PaymentSuccessEvent;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.EnableKafka;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.support.serializer.ErrorHandlingDeserializer;
import org.springframework.kafka.support.serializer.JacksonJsonDeserializer;

import java.util.HashMap;
import java.util.Map;

@EnableKafka
@Configuration
public class KafkaConfig {

    @Value("${spring.kafka.bootstrap-servers:localhost:9092}")
    private String bootstrapServers;

    @Value("${spring.kafka.consumer.group-id:ticketing-group}")
    private String groupId;

    @Bean
    public ConsumerFactory<String, PaymentSuccessEvent> consumerFactory() {
        Map<String, Object> props = new HashMap<>();
        props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        props.put(ConsumerConfig.GROUP_ID_CONFIG, groupId);

        StringDeserializer keyDeserializer = new StringDeserializer();
        JacksonJsonDeserializer<PaymentSuccessEvent> jacksonDeserializer =
                new JacksonJsonDeserializer<>(PaymentSuccessEvent.class);
        jacksonDeserializer.addTrustedPackages("*");

        ErrorHandlingDeserializer<PaymentSuccessEvent> errorHandlingDeserializer =
                new ErrorHandlingDeserializer<>(jacksonDeserializer);

        return new DefaultKafkaConsumerFactory<>(
                props,
                keyDeserializer,
                errorHandlingDeserializer
        );
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, PaymentSuccessEvent> kafkaListenerContainerFactory() {
        ConcurrentKafkaListenerContainerFactory<String, PaymentSuccessEvent> factory =
                new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(consumerFactory());
        return factory;
    }

    @Bean
    public ConsumerFactory<String, PaymentCanceledEvent> paymentCanceledConsumerFactory() {
        Map<String, Object> props = new HashMap<>();
        props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        props.put(ConsumerConfig.GROUP_ID_CONFIG, groupId);

        StringDeserializer keyDeserializer = new StringDeserializer();
        JacksonJsonDeserializer<PaymentCanceledEvent> jacksonDeserializer =
                new JacksonJsonDeserializer<>(PaymentCanceledEvent.class);
        jacksonDeserializer.addTrustedPackages("*");

        ErrorHandlingDeserializer<PaymentCanceledEvent> errorHandlingDeserializer =
                new ErrorHandlingDeserializer<>(jacksonDeserializer);

        return new DefaultKafkaConsumerFactory<>(
                props,
                keyDeserializer,
                errorHandlingDeserializer
        );
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, PaymentCanceledEvent>
            paymentCanceledKafkaListenerContainerFactory() {
        ConcurrentKafkaListenerContainerFactory<String, PaymentCanceledEvent> factory =
                new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(paymentCanceledConsumerFactory());
        return factory;
    }
}
