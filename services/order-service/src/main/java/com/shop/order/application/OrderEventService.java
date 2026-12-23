package com.shop.order.application;

import com.shop.events.OrderEvent;
import com.shop.events.OrderEventItem;
import com.shop.order.domain.Order;
import com.shop.order.domain.OutboxEvent;
import io.confluent.kafka.serializers.KafkaAvroSerializer;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Outbox pattern: saves the event in MySQL, in the same transaction as the order. */
@Service
public class OrderEventService {

    private static final String TOPIC = "order.events.v1";

    private final OutboxEventRepository outboxEventRepository;
    private final KafkaAvroSerializer avroSerializer;

    public OrderEventService(OutboxEventRepository outboxEventRepository, KafkaAvroSerializer avroSerializer) {
        this.outboxEventRepository = outboxEventRepository;
        this.avroSerializer = avroSerializer;
    }

    // MANDATORY = fail if the caller did not start a transaction
    @Transactional(propagation = Propagation.MANDATORY)
    public void saveEvent(String eventType, Order order, String reason) {
        String eventId = UUID.randomUUID().toString();
        Instant now = Instant.now();

        List<OrderEventItem> items = order.getItems().stream()
                .map(item -> new OrderEventItem(item.productId(), item.quantity()))
                .toList();
        OrderEvent event = new OrderEvent(
                eventId, eventType, now, order.getId(), order.getCustomerId(),
                order.getTotal().setScale(4, RoundingMode.UNNECESSARY), // the schema says 4 decimals
                order.getCurrency(), items, reason,
                order.getCourier(), order.getTrackingNumber());
        byte[] avro = avroSerializer.serialize(TOPIC, event);

        outboxEventRepository.save(new OutboxEvent(
                eventId, "order", order.getId().toString(), eventType, avro, now));
    }
}
