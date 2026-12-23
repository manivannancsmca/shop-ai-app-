package com.shop.notification.infrastructure;

import com.shop.events.OrderEvent;
import com.shop.notification.application.NotificationService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/** Something happened to an order: tell the customer. */
@Component
public class OrderEventListener {

    private static final String TOPIC = "order.events.v1";

    private final AvroEventReader avroEventReader;
    private final NotificationService notificationService;

    public OrderEventListener(AvroEventReader avroEventReader, NotificationService notificationService) {
        this.avroEventReader = avroEventReader;
        this.notificationService = notificationService;
    }

    @KafkaListener(topics = TOPIC)
    public void onOrderEvent(byte[] message) {
        notificationService.orderChanged((OrderEvent) avroEventReader.read(TOPIC, message));
    }
}
