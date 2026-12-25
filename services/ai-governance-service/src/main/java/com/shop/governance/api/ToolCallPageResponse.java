package com.shop.governance.api;

import com.shop.governance.domain.ToolCall;
import org.springframework.data.domain.Page;

import java.time.Instant;
import java.util.List;

public record ToolCallPageResponse(List<ToolCallResponse> calls, int page, int size, long total) {

    public record ToolCallResponse(String id, Instant occurredAt, String customerId, String tool, String result,
                                   String argumentHash, long durationMs, String traceId) {
    }

    public static ToolCallPageResponse from(Page<ToolCall> result) {
        List<ToolCallResponse> calls = result.getContent().stream()
                .map(call -> new ToolCallResponse(call.getEventId(), call.getOccurredAt(), call.getCustomerId(),
                        call.getTool(), call.getResult(), call.getArgumentHash(), call.getDurationMs(),
                        call.getTraceId()))
                .toList();
        return new ToolCallPageResponse(calls, result.getNumber(), result.getSize(), result.getTotalElements());
    }
}
