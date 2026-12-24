package com.shop.governance.infrastructure;

import com.shop.events.AiUsageEvent;
import com.shop.governance.application.UsageService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/** The assistant used the AI model: save it. */
@Component
public class UsageEventListener {

    private static final String TOPIC = "ai.usage.v1";

    private final AvroEventReader avroEventReader;
    private final UsageService usageService;

    public UsageEventListener(AvroEventReader avroEventReader, UsageService usageService) {
        this.avroEventReader = avroEventReader;
        this.usageService = usageService;
    }

    @KafkaListener(topics = TOPIC)
    public void onUsageEvent(byte[] message) {
        usageService.save((AiUsageEvent) avroEventReader.read(TOPIC, message));
    }
}
