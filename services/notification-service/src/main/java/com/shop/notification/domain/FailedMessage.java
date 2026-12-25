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

/** A Kafka message that a service could not handle. An admin can send it again. */
@Entity
@Table(name = "failed_messages")
public class FailedMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String deadLetterTopic;
    private int partitionNumber;
    private long messageOffset;

    private String topic;
    private String messageKey;
    private byte[] payload;
    private String eventType;
    private String service;
    private String problem;
    private Instant failedAt;

    @Enumerated(EnumType.STRING)
    private FailedMessageStatus status;

    /** Two admins can click at the same moment. Then the second one gets an error. */
    @Version
    private long version;

    protected FailedMessage() {
        // JPA needs an empty constructor
    }

    public FailedMessage(String deadLetterTopic, int partitionNumber, long messageOffset, String topic,
                         String messageKey, byte[] payload, String eventType, String service, String problem,
                         Instant failedAt) {
        this.deadLetterTopic = deadLetterTopic;
        this.partitionNumber = partitionNumber;
        this.messageOffset = messageOffset;
        this.topic = topic;
        this.messageKey = messageKey;
        this.payload = payload;
        this.eventType = eventType;
        this.service = service;
        this.problem = problem;
        this.failedAt = failedAt;
        this.status = FailedMessageStatus.OPEN;
    }

    public void markRetried() {
        checkIsOpen();
        status = FailedMessageStatus.RETRIED;
    }

    public void ignore() {
        checkIsOpen();
        status = FailedMessageStatus.IGNORED;
    }

    private void checkIsOpen() {
        if (status != FailedMessageStatus.OPEN) {
            throw new BusinessRuleException("ALREADY_DONE", "Somebody already took care of this message.");
        }
    }

    public Long getId() {
        return id;
    }

    public String getTopic() {
        return topic;
    }

    public String getMessageKey() {
        return messageKey;
    }

    public byte[] getPayload() {
        return payload;
    }

    public String getEventType() {
        return eventType;
    }

    public String getService() {
        return service;
    }

    public String getProblem() {
        return problem;
    }

    public Instant getFailedAt() {
        return failedAt;
    }

    public FailedMessageStatus getStatus() {
        return status;
    }
}
