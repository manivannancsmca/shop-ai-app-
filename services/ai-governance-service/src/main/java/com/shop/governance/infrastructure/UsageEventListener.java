package com.shop.governance.infrastructure;

import com.shop.events.AiUsageEvent;
import com.shop.events.AnswerPickedEvent;
import com.shop.events.AnswerRatedEvent;
import com.shop.events.GuardrailEvent;
import com.shop.events.ToolCalledEvent;
import com.shop.governance.application.PickedAnswerService;
import com.shop.governance.application.SafetyService;
import com.shop.governance.application.ToolCallService;
import com.shop.governance.application.UsageService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/** Saves what the assistant and commerce-mcp-server tell us. There are five kinds of events in this topic. */
@Component
public class UsageEventListener {

    private static final Logger log = LoggerFactory.getLogger(UsageEventListener.class);

    private static final String TOPIC = "ai.usage.v1";

    private final AvroEventReader avroEventReader;
    private final UsageService usageService;
    private final SafetyService safetyService;
    private final ToolCallService toolCallService;
    private final PickedAnswerService pickedAnswerService;

    public UsageEventListener(AvroEventReader avroEventReader, UsageService usageService,
                              SafetyService safetyService, ToolCallService toolCallService,
                              PickedAnswerService pickedAnswerService) {
        this.avroEventReader = avroEventReader;
        this.usageService = usageService;
        this.safetyService = safetyService;
        this.toolCallService = toolCallService;
        this.pickedAnswerService = pickedAnswerService;
    }

    @KafkaListener(topics = TOPIC)
    public void onEvent(byte[] message) {
        switch (avroEventReader.read(TOPIC, message)) {
            case AiUsageEvent event -> usageService.save(event);
            case GuardrailEvent event -> safetyService.save(event);
            case AnswerRatedEvent event -> safetyService.save(event);
            case AnswerPickedEvent event -> pickedAnswerService.save(event);
            case ToolCalledEvent event -> toolCallService.save(event);
            case Object other -> log.info("We do not need this event: {}", other.getClass().getSimpleName());
        }
    }
}
