package com.shop.productquery.infrastructure;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.BackOff;
import org.springframework.util.backoff.ExponentialBackOff;
import org.springframework.util.backoff.FixedBackOff;

/** What to do when ProductEventListener throws an exception. */
@Configuration
public class KafkaErrorConfig {

    /**
     * Try 5 times in total, waiting 1, 2, 4 and 8 seconds between tries.
     * If it still fails, move the message to the topic product.events.v1-dlt
     * and continue with the next message.
     *
     * But if Elasticsearch is down, the message is fine and the next one would fail too.
     * Then we wait and try the same message every 5 seconds, until Elasticsearch is back.
     */
    @Bean
    public DefaultErrorHandler kafkaErrorHandler(KafkaTemplate<?, ?> kafkaTemplate) {
        ExponentialBackOff backOff = new ExponentialBackOff(1000, 2);
        backOff.setMaxAttempts(4); // 1 first try + 4 retries

        DefaultErrorHandler errorHandler =
                new DefaultErrorHandler(new DeadLetterPublishingRecoverer(kafkaTemplate), backOff);

        // Thrown by checkIsAvro() in the listener. A broken message will never become correct,
        // so do not retry it.
        errorHandler.addNotRetryableExceptions(IllegalArgumentException.class);

        // null means: use the normal 5 tries from above
        errorHandler.setBackOffFunction((message, exception) ->
                isElasticsearchDown(exception) ? tryForever() : null);
        return errorHandler;
    }

    private BackOff tryForever() {
        return new FixedBackOff(5000, FixedBackOff.UNLIMITED_ATTEMPTS);
    }

    /** Kafka puts our exception into its own one, so we look at the causes too. */
    static boolean isElasticsearchDown(Throwable exception) {
        while (exception != null) {
            if (exception instanceof DataAccessResourceFailureException) {
                return true;
            }
            exception = exception.getCause();
        }
        return false;
    }
}
