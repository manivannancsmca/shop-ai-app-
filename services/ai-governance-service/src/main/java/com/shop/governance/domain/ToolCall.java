package com.shop.governance.domain;

import com.shop.events.ToolCalledEvent;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/** The AI called a tool for a customer, or it was not allowed to. Nobody may change it, so there is no method for that. */
@Entity
@Table(name = "tool_calls")
public class ToolCall {

    private static final int MAX_NAME = 100;

    @Id
    private String eventId;

    private Instant occurredAt;
    private String customerId;
    private String tool;
    private String result;
    private String argumentHash;
    private long durationMs;
    private String traceId;

    /** The words for the search of the admin, see SearchText. */
    private byte[] searchText;

    protected ToolCall() {
        // JPA needs an empty constructor
    }

    public ToolCall(ToolCalledEvent event) {
        this.eventId = event.getEventId();
        this.occurredAt = event.getOccurredAt();
        this.customerId = event.getCustomerId();
        // A denied tool can have any name, because the caller invented it
        String name = event.getTool();
        this.tool = name.length() > MAX_NAME ? name.substring(0, MAX_NAME) : name;
        this.result = event.getResult();
        this.argumentHash = event.getArgumentHash();
        this.durationMs = event.getDurationMs();
        this.traceId = event.getTraceId();
        this.searchText = SearchText.of(tool, customerId, traceId);
    }

    public byte[] getSearchText() {
        return searchText;
    }

    public String getEventId() {
        return eventId;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }

    public String getCustomerId() {
        return customerId;
    }

    public String getTool() {
        return tool;
    }

    public String getResult() {
        return result;
    }

    public String getArgumentHash() {
        return argumentHash;
    }

    public long getDurationMs() {
        return durationMs;
    }

    public String getTraceId() {
        return traceId;
    }
}
