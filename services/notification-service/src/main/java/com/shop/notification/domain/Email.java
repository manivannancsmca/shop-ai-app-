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
import java.util.List;

/** An email that must be sent. EmailJob sends it a few seconds later. */
@Entity
@Table(name = "emails")
public class Email {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String customerId;
    private String subject;
    private String text;

    @Enumerated(EnumType.STRING)
    private EmailStatus status;

    private int failedTries;
    private Instant nextTryAt;

    protected Email() {
        // JPA needs an empty constructor
    }

    public Email(String customerId, String subject, String text) {
        this.customerId = customerId;
        this.subject = subject;
        this.text = text;
        this.status = EmailStatus.WAITING;
        this.failedTries = 0;
        this.nextTryAt = Instant.now();
    }

    public void markSent() {
        status = EmailStatus.SENT;
    }

    /** Waits longer after each failed try. When there is no delay left, we give up. */
    public void tryFailed(List<Duration> retryDelays) {
        if (failedTries < retryDelays.size()) {
            nextTryAt = Instant.now().plus(retryDelays.get(failedTries));
        } else {
            status = EmailStatus.FAILED;
        }
        failedTries = failedTries + 1;
    }

    public Long getId() {
        return id;
    }

    public String getCustomerId() {
        return customerId;
    }

    public String getSubject() {
        return subject;
    }

    public String getText() {
        return text;
    }

    public EmailStatus getStatus() {
        return status;
    }

    public Instant getNextTryAt() {
        return nextTryAt;
    }
}
