package com.shop.commercemcp.application;

import java.time.Duration;
import java.util.Map;

/** An AI application called a tool, or tried to. */
public record ToolCall(String customerId, String tool, Result result, Map<String, Object> arguments,
                       Duration duration) {

    public enum Result {
        OK,
        FAILED,
        DENIED // this caller may not use this tool, or there is no such tool
    }
}
