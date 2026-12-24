package com.shop.productcommand.infrastructure;

import com.shop.events.OrderEvent;
import com.shop.productcommand.application.ReviewService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/** An order was delivered: now the customer can review the products. */
@Component
public class OrderEventListener {

    private static final String TOPIC = "order.events.v1";

    private final AvroEventReader avroEventReader;
    private final ReviewService reviewService;

    public OrderEventListener(AvroEventReader avroEventReader, ReviewService reviewService) {
        this.avroEventReader = avroEventReader;
        this.reviewService = reviewService;
    }

    @KafkaListener(topics = TOPIC)
    public void onOrderEvent(byte[] message) {
        OrderEvent event = (OrderEvent) avroEventReader.read(TOPIC, message);
        if (event.getEventType().equals("OrderDelivered")) {
            reviewService.orderDelivered(event);
        }
    }
}
