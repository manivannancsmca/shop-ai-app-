package com.shop.notification.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;

/** A question of a customer to our team. It gets one answer. */
@Entity
@Table(name = "support_requests")
public class SupportRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String customerId;
    private String text;

    /** What "Ask Kadai" said before, if the customer did not like it. It comes from the browser. */
    private String kadaiAnswer;

    @Enumerated(EnumType.STRING)
    private SupportStatus status;

    private String answer;
    private Instant createdAt;
    private Instant answeredAt;

    /** Two admins can answer at the same moment. Then the second one gets an error. */
    @Version
    private long version;

    protected SupportRequest() {
        // JPA needs an empty constructor
    }

    public SupportRequest(String customerId, String text, String kadaiAnswer) {
        this.customerId = customerId;
        this.text = text;
        this.kadaiAnswer = kadaiAnswer;
        this.status = SupportStatus.OPEN;
        this.createdAt = Instant.now();
    }

    public void answer(String newAnswer) {
        if (status != SupportStatus.OPEN) {
            throw new BusinessRuleException("ALREADY_ANSWERED", "This question already has an answer.");
        }
        answer = newAnswer;
        answeredAt = Instant.now();
        status = SupportStatus.ANSWERED;
    }

    /** The number that the customer sees. */
    public String getNumber() {
        return "S-" + id;
    }

    public Long getId() {
        return id;
    }

    public String getCustomerId() {
        return customerId;
    }

    public String getText() {
        return text;
    }

    public String getKadaiAnswer() {
        return kadaiAnswer;
    }

    public SupportStatus getStatus() {
        return status;
    }

    public String getAnswer() {
        return answer;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getAnsweredAt() {
        return answeredAt;
    }
}
