package com.shop.governance.domain;

import com.shop.events.AiUsageEvent;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/** The AI model worked once for a customer. This is a receipt, so there is no method to change it. */
@Entity
@Table(name = "ai_usage")
public class AiUsage {

    @Id
    private String eventId;

    private Instant occurredAt;
    private LocalDate usageDay;
    private String customerId;
    private String feature;
    private String model;
    private String promptVersion;
    private long inputTokens;
    private long outputTokens;
    private int rounds;
    private long durationMs;
    private boolean finished;
    private boolean estimated;
    private BigDecimal cost;

    protected AiUsage() {
        // JPA needs an empty constructor
    }

    public AiUsage(AiUsageEvent event, LocalDate usageDay, BigDecimal cost) {
        this.eventId = event.getEventId();
        this.occurredAt = event.getOccurredAt();
        this.usageDay = usageDay;
        this.customerId = event.getCustomerId();
        this.feature = event.getFeature();
        this.model = event.getModel();
        this.promptVersion = event.getPromptVersion();
        this.inputTokens = event.getInputTokens();
        this.outputTokens = event.getOutputTokens();
        this.rounds = event.getRounds();
        this.durationMs = event.getDurationMs();
        this.finished = event.getFinished();
        this.estimated = event.getEstimated();
        this.cost = cost;
    }

    public LocalDate getUsageDay() {
        return usageDay;
    }

    public BigDecimal getCost() {
        return cost;
    }
}
