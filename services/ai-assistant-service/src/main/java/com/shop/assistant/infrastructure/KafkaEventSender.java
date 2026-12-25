package com.shop.assistant.infrastructure;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

/**
 * Sends an event directly to Kafka, without an outbox. This service has no MySQL database.
 * If Kafka is down, we can lose an event. For an order this would be bad. Here one line in a report is missing,
 * and the customer still gets the answer.
 */
@Component
public class KafkaEventSender {

    private static final Logger log = LoggerFactory.getLogger(KafkaEventSender.class);

    private static final String TOPIC = "ai.usage.v1";

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public KafkaEventSender(KafkaTemplate<String, Object> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    /** The log gets only the kind of the event. The text of a customer does not belong there. */
    public void send(String key, Object event) {
        String name = event.getClass().getSimpleName();
        try {
            kafkaTemplate.send(TOPIC, key, event).whenComplete((sent, problem) -> {
                if (problem != null) {
                    log.error("The {} was not sent", name, problem);
                }
            });
        } catch (RuntimeException exception) {
            log.error("The {} was not sent", name, exception);
        }
    }
}
