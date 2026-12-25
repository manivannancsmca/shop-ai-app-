package com.shop.order.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/** One event about an order, for the admin. It already happened, so there is no method to change it. */
@Entity
@Table(name = "saga_event")
public class SagaEvent {

    @Id
    private String eventId;

    private Long orderId;
    private String service;
    private String eventType;
    private String note;
    private Long returnId;
    private Instant occurredAt;
    private Instant savedAt;

    protected SagaEvent() {
        // JPA needs an empty constructor
    }

    public SagaEvent(String eventId, Long orderId, String service, String eventType, String note, Long returnId,
                     Instant occurredAt) {
        this.eventId = eventId;
        this.orderId = orderId;
        this.service = service;
        this.eventType = eventType;
        this.note = note;
        this.returnId = returnId;
        this.occurredAt = occurredAt;
        this.savedAt = Instant.now();
    }

    public String getService() {
        return service;
    }

    public String getEventType() {
        return eventType;
    }

    /** The reason, or why the event changed nothing. Often null. */
    public String getNote() {
        return note;
    }

    public Long getReturnId() {
        return returnId;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }

    public Instant getSavedAt() {
        return savedAt;
    }
}
