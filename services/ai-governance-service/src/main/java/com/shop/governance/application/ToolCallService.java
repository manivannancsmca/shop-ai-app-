package com.shop.governance.application;

import com.shop.events.ToolCalledEvent;
import com.shop.governance.domain.ToolCall;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Which tools did the AI use, and for whom? */
@Service
public class ToolCallService {

    private final ToolCallRepository toolCallRepository;
    private final SafetyFinder safetyFinder;

    public ToolCallService(ToolCallRepository toolCallRepository, SafetyFinder safetyFinder) {
        this.toolCallRepository = toolCallRepository;
        this.safetyFinder = safetyFinder;
    }

    @Transactional
    public void save(ToolCalledEvent event) {
        if (!toolCallRepository.existsById(event.getEventId())) { // Kafka can deliver an event twice
            toolCallRepository.save(new ToolCall(event));
        }
    }

    @Transactional(readOnly = true)
    public Page<ToolCall> list(String text, String result, String customerId, int page, int size) {
        return load(safetyFinder.findToolCalls(text, result, customerId, PageRequest.of(page, size)));
    }

    /** The database gives them in any order, so we put them in the order of the ids. */
    private Page<ToolCall> load(Page<String> ids) {
        Map<String, ToolCall> calls = toolCallRepository.findAllById(ids.getContent()).stream()
                .collect(Collectors.toMap(ToolCall::getEventId, Function.identity()));
        return ids.map(calls::get);
    }
}
