package com.shop.assistant.infrastructure;

import com.shop.assistant.application.ModelResult;
import com.shop.assistant.application.UsagePublisher;
import com.shop.events.AiUsageEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.UUID;

/**
 * Sends the event directly to Kafka, without an outbox. This service has no MySQL database.
 * If Kafka is down, we can lose an event. For an order this would be bad. Here one line in a report is missing,
 * and the customer still gets the answer.
 */
@Component
public class KafkaUsagePublisher implements UsagePublisher {

    private static final Logger log = LoggerFactory.getLogger(KafkaUsagePublisher.class);

    private static final String TOPIC = "ai.usage.v1";

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final String model;

    public KafkaUsagePublisher(KafkaTemplate<String, Object> kafkaTemplate,
                               @Value("${spring.ai.ollama.chat.model}") String model) {
        this.kafkaTemplate = kafkaTemplate;
        this.model = model;
    }

    @Override
    public void publish(String customerId, String feature, ModelResult result) {
        AiUsageEvent event = AiUsageEvent.newBuilder()
                .setEventId(UUID.randomUUID().toString())
                .setEventType("AiUsageRecorded")
                .setOccurredAt(Instant.now())
                .setCustomerId(customerId)
                .setFeature(feature)
                .setModel(model)
                .setPromptVersion(result.promptVersion())
                .setInputTokens(result.inputTokens())
                .setOutputTokens(result.outputTokens())
                .setRounds(result.rounds())
                .setDurationMs(result.duration().toMillis())
                .setFinished(result.text() != null)
                .build();
        try {
            kafkaTemplate.send(TOPIC, customerId, event).whenComplete((sent, problem) -> {
                if (problem != null) {
                    log.error("The AI usage was not sent: {}", event, problem);
                }
            });
        } catch (RuntimeException exception) {
            log.error("The AI usage was not sent: {}", event, exception);
        }
    }
}
