package com.shop.governance.application;

import com.shop.events.ToolCalledEvent;
import com.shop.governance.domain.ToolCall;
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
            ToolCall saved = toolCallRepository.saveAndFlush(new ToolCall(event));
            safetyFinder.addToolCall(saved.getEventId(), saved.getSearchText());
        }
    }

    @Transactional(readOnly = true)
    public Found<ToolCall> list(String text, String result, String customerId, ListOptions options, int page, int size) {
        return load(safetyFinder.findToolCalls(text, result, customerId, options, page, size));
    }

    /** The database gives them in any order, so we put them in the order of the ids. */
    private Found<ToolCall> load(Found<String> found) {
        Map<String, ToolCall> calls = toolCallRepository.findAllById(found.rows()).stream()
                .collect(Collectors.toMap(ToolCall::getEventId, Function.identity()));
        return found.withRows(found.rows().stream().map(calls::get).toList());
    }
}
