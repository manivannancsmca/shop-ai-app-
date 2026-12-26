package com.shop.notification.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Duration;
import java.time.Instant;

/** One problem, from the moment we saw it until it was gone. */
@Entity
@Table(name = "alerts")
public class Alert {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    private AlertKind kind;

    /** Only if the problem is about one order. */
    private Long orderId;

    private String text;
    private Instant startedAt;
    private Instant lastSentAt;
    private Instant endedAt;

    protected Alert() {
        // JPA needs an empty constructor
    }

    public Alert(AlertKind kind, String text) {
        this(kind, null, text);
    }

    public Alert(AlertKind kind, Long orderId, String text) {
        this.kind = kind;
        this.orderId = orderId;
        this.text = text;
        this.startedAt = Instant.now();
        this.lastSentAt = startedAt;
    }

    /** The problem is still there, but perhaps with another number. */
    public void changeText(String newText) {
        text = newText;
    }

    public boolean needsReminder(Duration remindAfter) {
        return lastSentAt.isBefore(Instant.now().minus(remindAfter));
    }

    public void markSent() {
        lastSentAt = Instant.now();
    }

    public void end() {
        endedAt = Instant.now();
    }

    /** The page of the admin area that helps. */
    public String getPage() {
        return orderId == null ? kind.getPage() : kind.getPage() + "/" + orderId;
    }

    public Long getId() {
        return id;
    }

    public AlertKind getKind() {
        return kind;
    }

    public String getText() {
        return text;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public Instant getEndedAt() {
        return endedAt;
    }
}
