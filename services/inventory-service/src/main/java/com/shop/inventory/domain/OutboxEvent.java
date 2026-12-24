package com.shop.inventory.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/** One event waiting to be sent to Kafka. Debezium reads this table. */
@Entity
@Table(name = "outbox_event")
public class OutboxEvent {

    @Id
    private String id;

    /** "inventory" here becomes the Kafka topic "inventory.events.v1". */
    private String aggregateType;

    /** The order id. It is the Kafka message key, so events of one order stay in order. */
    private String aggregateId;

    private String eventType;

    /** The event in Avro format. Avro is binary, so this is bytes and not text. */
    private byte[] payload;

    private Instant createdAt;

    /** The request that made this event, only for the monitoring. Null if the monitoring is off. */
    private String traceParent;

    protected OutboxEvent() {
        // JPA needs an empty constructor
    }

    public OutboxEvent(String id, String aggregateType, String aggregateId,
                       String eventType, byte[] payload, Instant createdAt, String traceParent) {
        this.id = id;
        this.aggregateType = aggregateType;
        this.aggregateId = aggregateId;
        this.eventType = eventType;
        this.payload = payload;
        this.createdAt = createdAt;
        this.traceParent = traceParent;
    }

    public String getEventType() {
        return eventType;
    }

    public byte[] getPayload() {
        return payload;
    }
}
