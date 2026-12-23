package com.shop.cart.infrastructure;

import com.shop.cart.application.CartService;
import com.shop.events.OrderEvent;
import com.shop.events.OrderEventItem;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;

/** The customer placed an order: take the ordered products out of the cart. */
@Component
public class OrderEventListener {

    private static final String TOPIC = "order.events.v1";

    private final AvroEventReader avroEventReader;
    private final CartService cartService;
    private final StringRedisTemplate redis;

    public OrderEventListener(AvroEventReader avroEventReader, CartService cartService, StringRedisTemplate redis) {
        this.avroEventReader = avroEventReader;
        this.cartService = cartService;
        this.redis = redis;
    }

    @KafkaListener(topics = TOPIC)
    public void onOrderEvent(byte[] message) {
        OrderEvent event = (OrderEvent) avroEventReader.read(TOPIC, message);
        if (!event.getEventType().equals("OrderPlaced")) {
            return;
        }

        // Kafka can deliver an event twice. The customer may have added the product again
        // in the meantime, so we remember each event for 30 days, as long as Kafka keeps it.
        Boolean isNew = redis.opsForValue()
                .setIfAbsent("handled-event:" + event.getEventId(), "yes", Duration.ofDays(30));
        if (Boolean.TRUE.equals(isNew)) {
            List<Long> productIds = event.getItems().stream().map(OrderEventItem::getProductId).toList();
            cartService.removeOrderedItems(event.getCustomerId(), productIds);
        }
    }
}
