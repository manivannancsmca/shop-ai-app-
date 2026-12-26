package com.shop.governance.application;

import com.shop.events.ToolCalledEvent;
import com.shop.governance.domain.ToolCall;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Which tools did the AI use, and for whom? */
@Service
public class ToolCallService {

    private static final Sort NEWEST_FIRST = Sort.by(Sort.Direction.DESC, "occurredAt", "eventId");

    private final ToolCallRepository toolCallRepository;

    public ToolCallService(ToolCallRepository toolCallRepository) {
        this.toolCallRepository = toolCallRepository;
    }

    @Transactional
    public void save(ToolCalledEvent event) {
        if (!toolCallRepository.existsById(event.getEventId())) { // Kafka can deliver an event twice
            toolCallRepository.save(new ToolCall(event));
        }
    }

    @Transactional(readOnly = true)
    public Page<ToolCall> list(String text, String result, String customerId, int page, int size) {
        return toolCallRepository.findAll(SafetyFilter.toolCalls(text, result, customerId),
                PageRequest.of(page, size, NEWEST_FIRST));
    }
}
