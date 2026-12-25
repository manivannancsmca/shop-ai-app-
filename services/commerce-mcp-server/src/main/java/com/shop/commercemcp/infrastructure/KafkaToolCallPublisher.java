package com.shop.commercemcp.infrastructure;

import com.shop.commercemcp.application.ArgumentHash;
import com.shop.commercemcp.application.ToolCall;
import com.shop.commercemcp.application.ToolCall.Result;
import com.shop.commercemcp.application.ToolCallPublisher;
import com.shop.events.ToolCalledEvent;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.SpanContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.UUID;

/**
 * Sends the event directly to Kafka, without an outbox, because this service has no database.
 * If Kafka is down, the event is lost. Then only the line in our log is left.
 */
@Component
public class KafkaToolCallPublisher implements ToolCallPublisher {

    private static final Logger log = LoggerFactory.getLogger(KafkaToolCallPublisher.class);

    private static final String TOPIC = "ai.usage.v1";

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public KafkaToolCallPublisher(KafkaTemplate<String, Object> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    @Override
    public void publish(ToolCall call) {
        try {
            kafkaTemplate.send(TOPIC, call.customerId(), toEvent(call)).whenComplete((sent, problem) -> {
                if (problem != null) {
                    log.error("The event about {} was not sent", call.tool(), problem);
                }
            });
        } catch (RuntimeException exception) {
            log.error("The event about {} was not sent", call.tool(), exception);
        }
    }

    private ToolCalledEvent toEvent(ToolCall call) {
        return ToolCalledEvent.newBuilder()
                .setEventId(UUID.randomUUID().toString())
                .setEventType("ToolCalled")
                .setOccurredAt(Instant.now())
                .setCustomerId(call.customerId())
                .setTool(call.tool())
                .setResult(call.result().name())
                .setArgumentHash(call.result() == Result.DENIED ? "" : ArgumentHash.of(call.arguments()))
                .setDurationMs(call.duration().toMillis())
                .setTraceId(getTraceId())
                .build();
    }

    private String getTraceId() {
        SpanContext span = Span.current().getSpanContext();
        return span.isValid() ? span.getTraceId() : "";
    }
}
