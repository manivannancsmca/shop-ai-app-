package com.shop.order.application;

import com.shop.events.OrderEvent;
import com.shop.events.OrderEventItem;
import com.shop.order.domain.Order;
import com.shop.order.domain.OrderReturn;
import com.shop.order.domain.OutboxEvent;
import com.shop.order.domain.SagaEvent;
import io.confluent.kafka.serializers.KafkaAvroSerializer;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Outbox pattern: saves the event in MySQL, in the same transaction as the order.
 * We save it a second time for the history of the order, because the outbox is cleaned after some days.
 */
@Service
public class OrderEventService {

    private static final String TOPIC = "order.events.v1";

    private final OutboxEventRepository outboxEventRepository;
    private final SagaEventRepository sagaEventRepository;
    private final KafkaAvroSerializer avroSerializer;

    public OrderEventService(OutboxEventRepository outboxEventRepository,
                             SagaEventRepository sagaEventRepository, KafkaAvroSerializer avroSerializer) {
        this.outboxEventRepository = outboxEventRepository;
        this.sagaEventRepository = sagaEventRepository;
        this.avroSerializer = avroSerializer;
    }

    // MANDATORY = fail if the caller did not start a transaction
    @Transactional(propagation = Propagation.MANDATORY)
    public void saveEvent(String eventType, Order order, String reason) {
        List<OrderEventItem> items = order.getItems().stream()
                .map(item -> new OrderEventItem(item.productId(), item.quantity()))
                .toList();
        saveInOutbox(new OrderEvent(
                UUID.randomUUID().toString(), eventType, Instant.now(), order.getId(), order.getCustomerId(),
                order.getTotal().setScale(4, RoundingMode.UNNECESSARY), // the schema says 4 decimals
                order.getCurrency(), items, reason,
                order.getCourier(), order.getTrackingNumber(), null, 0, order.getDeliveryTime()));
    }

    /** Only the returned product is in the event, and the total is the money for it. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void saveReturnEvent(String eventType, OrderReturn orderReturn) {
        saveInOutbox(new OrderEvent(
                UUID.randomUUID().toString(), eventType, Instant.now(),
                orderReturn.getOrderId(), orderReturn.getCustomerId(),
                orderReturn.getRefundAmount().setScale(4, RoundingMode.UNNECESSARY),
                orderReturn.getCurrency(),
                List.of(new OrderEventItem(orderReturn.getProductId(), orderReturn.getQuantity())),
                orderReturn.getAnswer(), orderReturn.getCourier(), orderReturn.getTrackingNumber(),
                orderReturn.getId(), orderReturn.getDamagedQuantity(), null));
    }

    private void saveInOutbox(OrderEvent event) {
        byte[] avro = avroSerializer.serialize(TOPIC, event);
        outboxEventRepository.save(new OutboxEvent(
                event.getEventId(), "order", String.valueOf(event.getOrderId()), event.getEventType(), avro,
                event.getOccurredAt(), CurrentTrace.get()));
        sagaEventRepository.save(new SagaEvent(event.getEventId(), event.getOrderId(), "order-service",
                event.getEventType(), event.getReason(), event.getReturnId(), event.getOccurredAt()));
    }
}
