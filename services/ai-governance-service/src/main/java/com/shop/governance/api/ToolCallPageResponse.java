package com.shop.governance.api;

import com.shop.governance.application.Found;
import com.shop.governance.domain.ToolCall;

import java.time.Instant;
import java.util.List;

/** hasMore: there are more rows than the total, because a search stops at 1000. */
public record ToolCallPageResponse(List<ToolCallResponse> calls, int page, int size, long total, boolean hasMore) {

    public record ToolCallResponse(String id, Instant occurredAt, String customerId, String tool, String result,
                                   String argumentHash, long durationMs, String traceId) {
    }

    public static ToolCallPageResponse from(Found<ToolCall> result) {
        List<ToolCallResponse> calls = result.rows().stream()
                .map(call -> new ToolCallResponse(call.getEventId(), call.getOccurredAt(), call.getCustomerId(),
                        call.getTool(), call.getResult(), call.getArgumentHash(), call.getDurationMs(),
                        call.getTraceId()))
                .toList();
        return new ToolCallPageResponse(calls, result.page(), result.size(), result.total(), result.hasMore());
    }
}
