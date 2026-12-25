package com.shop.notification.infrastructure;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.ExponentialBackOff;
import org.springframework.util.backoff.FixedBackOff;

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

        // FailedMessageListener reads the dead-letter topics. There is no topic after them, so it
        // must never give up: try again every 10 seconds, for example until MySQL is back.
        errorHandler.setBackOffFunction((message, exception) -> message.topic().endsWith("-dlt")
                ? new FixedBackOff(10_000, FixedBackOff.UNLIMITED_ATTEMPTS) : null); // null = the normal way
        return errorHandler;
    }
}
