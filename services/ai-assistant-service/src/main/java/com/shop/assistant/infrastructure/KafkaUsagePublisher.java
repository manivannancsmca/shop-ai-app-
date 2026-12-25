package com.shop.assistant.infrastructure;

import com.shop.assistant.application.ModelResult;
import com.shop.assistant.application.UsagePublisher;
import com.shop.events.AiUsageEvent;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.UUID;

@Component
public class KafkaUsagePublisher implements UsagePublisher {

    private final KafkaEventSender eventSender;
    private final String model;

    public KafkaUsagePublisher(KafkaEventSender eventSender,
                               @Value("${spring.ai.ollama.chat.model}") String model) {
        this.eventSender = eventSender;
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
                .setFinished(result.text() != null && !result.stopped())
                .setEstimated(result.stopped())
                .build();
        eventSender.send(customerId, event);
    }
}
