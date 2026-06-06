package com.imart.orderservice.config;

import com.imart.orderservice.kafka.event.OrderInitiateEvent;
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

import java.util.HashMap;
import java.util.Map;

@Configuration
public class KafkaConfig {

    @Value("${spring.kafka.bootstrap-servers}")
    private String bootstrapServers;

    @Value("${spring.kafka.consumer.group-id}")
    private String groupId;

    /**
     * Consumer factory for OrderInitiateEvent.
     *
     * The cart-service producer stamps each message with a __TypeId__ header
     * pointing to com.imart.cartservice.kafka.event.OrderInitiateEvent — a class
     * that does not exist in this service's classpath.
     *
     * Setting USE_TYPE_INFO_HEADERS = false tells the deserializer to ignore that
     * header entirely and always deserialize to the explicitly configured target type.
     */
    @Bean
    public ConsumerFactory<String, OrderInitiateEvent> orderInitiateConsumerFactory() {
        JsonDeserializer<OrderInitiateEvent> deserializer =
                new JsonDeserializer<>(OrderInitiateEvent.class);

        // Ignore __TypeId__ header — use the explicitly declared target type instead
        deserializer.setUseTypeHeaders(false);
        // Trust all packages — OrderInitiateEvent fields may reference nested types
        deserializer.addTrustedPackages("*");

        // Wrap in ErrorHandlingDeserializer so poison-pill messages are caught
        // gracefully by the DefaultErrorHandler instead of crashing the poll loop
        ErrorHandlingDeserializer<OrderInitiateEvent> errorHandlingDeserializer =
                new ErrorHandlingDeserializer<>(deserializer);

        Map<String, Object> props = new HashMap<>();
        props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        props.put(ConsumerConfig.GROUP_ID_CONFIG, groupId);
        props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        props.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, false);

        return new DefaultKafkaConsumerFactory<>(
                props,
                new StringDeserializer(),
                errorHandlingDeserializer
        );
    }

    /**
     * Listener container factory wired to the typed consumer factory above.
     * The @KafkaListener in OrderEventConsumer must reference this factory via
     * containerFactory = "orderInitiateListenerFactory".
     */
    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, OrderInitiateEvent> orderInitiateListenerFactory() {
        ConcurrentKafkaListenerContainerFactory<String, OrderInitiateEvent> factory =
                new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(orderInitiateConsumerFactory());
        return factory;
    }
}
