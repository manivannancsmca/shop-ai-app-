package com.shop.productcommand.infrastructure;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.ExponentialBackOff;

/** What to do when a Kafka listener throws an exception. */
@Configuration
public class KafkaErrorConfig {

    /**
     * Try 5 times in total, waiting 1, 2, 4 and 8 seconds between tries.
     * If it still fails, move the message to the dead-letter topic (same name + "-dlt")
     * and continue with the next message.
     */
    @Bean
    public DefaultErrorHandler kafkaErrorHandler(KafkaTemplate<?, ?> kafkaTemplate) {
        ExponentialBackOff backOff = new ExponentialBackOff(1000, 2);
        backOff.setMaxAttempts(4); // 1 first try + 4 retries

        DefaultErrorHandler errorHandler =
                new DefaultErrorHandler(new DeadLetterPublishingRecoverer(kafkaTemplate), backOff);

        // Thrown by AvroEventReader. A broken message will never become correct,
        // so do not retry it.
        errorHandler.addNotRetryableExceptions(IllegalArgumentException.class);
        return errorHandler;
    }
}
