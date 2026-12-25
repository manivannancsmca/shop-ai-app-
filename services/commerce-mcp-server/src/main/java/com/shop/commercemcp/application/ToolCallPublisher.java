package com.shop.commercemcp.application;

/** Tells ai-governance-service about each call of a tool. */
public interface ToolCallPublisher {

    /** Never throws an exception: the customer must get an answer, also if this does not work. */
    void publish(ToolCall call);
}
