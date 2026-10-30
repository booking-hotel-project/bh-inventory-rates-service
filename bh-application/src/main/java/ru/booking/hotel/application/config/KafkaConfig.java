package ru.booking.hotel.application.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.EnableKafka;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

@Configuration
@EnableKafka
public class KafkaConfig {

    @Bean
    public NewTopic inventoryReserveRequestedTopic(
            @Value("${app.kafka.topics.inventory-reserve-requested}") String name) {
        return topic(name);
    }

    @Bean
    public NewTopic inventoryReleaseRequestedTopic(
            @Value("${app.kafka.topics.inventory-release-requested}") String name) {
        return topic(name);
    }

    @Bean
    public NewTopic inventoryReservedTopic(
            @Value("${app.kafka.topics.inventory-reserved}") String name) {
        return topic(name);
    }

    @Bean
    public NewTopic inventoryReservationFailedTopic(
            @Value("${app.kafka.topics.inventory-reservation-failed}") String name) {
        return topic(name);
    }

    @Bean
    public NewTopic roomStatusChangedTopic(
            @Value("${app.kafka.topics.room-status-changed}") String name) {
        return topic(name);
    }

    @Bean
    public NewTopic roomOutOfServiceTopic(
            @Value("${app.kafka.topics.room-out-of-service}") String name) {
        return topic(name);
    }

    @Bean
    public DefaultErrorHandler kafkaErrorHandler() {
        return new DefaultErrorHandler(new FixedBackOff(1000L, 3L));
    }

    private NewTopic topic(String name) {
        return TopicBuilder.name(name)
                .partitions(3)
                .replicas(1)
                .build();
    }
}
