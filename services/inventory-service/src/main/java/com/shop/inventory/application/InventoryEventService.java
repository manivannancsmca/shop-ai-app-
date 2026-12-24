package com.shop.inventory.application;

import com.shop.events.InventoryEvent;
import com.shop.events.OrderEvent;
import com.shop.inventory.domain.OutboxEvent;
import io.confluent.kafka.serializers.KafkaAvroSerializer;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

/** Outbox pattern: saves the event in MySQL, in the same transaction as the stock change. */
@Service
public class InventoryEventService {

    private static final String TOPIC = "inventory.events.v1";

    private final OutboxEventRepository outboxEventRepository;
    private final KafkaAvroSerializer avroSerializer;

    public InventoryEventService(OutboxEventRepository outboxEventRepository, KafkaAvroSerializer avroSerializer) {
        this.outboxEventRepository = outboxEventRepository;
        this.avroSerializer = avroSerializer;
    }

    // MANDATORY = fail if the caller did not start a transaction
    @Transactional(propagation = Propagation.MANDATORY)
    public void saveEvent(String eventType, OrderEvent order, String reason) {
        String eventId = UUID.randomUUID().toString();
        Instant now = Instant.now();

        InventoryEvent event = new InventoryEvent(
                eventId, eventType, now, order.getOrderId(), order.getTotal(), order.getCurrency(), reason,
                order.getCustomerId());
        byte[] avro = avroSerializer.serialize(TOPIC, event);

        outboxEventRepository.save(new OutboxEvent(
                eventId, "inventory", String.valueOf(order.getOrderId()), eventType, avro, now, CurrentTrace.get()));
    }
}
