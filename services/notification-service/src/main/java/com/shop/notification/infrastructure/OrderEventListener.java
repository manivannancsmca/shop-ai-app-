package com.shop.notification.infrastructure;

import com.shop.events.OrderEvent;
import com.shop.notification.application.NotificationService;
import com.shop.notification.application.OrderChanged;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/** Something happened to an order: tell the customer, and the admins who look at the order list. */
@Component
public class OrderEventListener {

    private static final String TOPIC = "order.events.v1";

    private final AvroEventReader avroEventReader;
    private final NotificationService notificationService;
    private final ApplicationEventPublisher publisher;

    public OrderEventListener(AvroEventReader avroEventReader, NotificationService notificationService,
                              ApplicationEventPublisher publisher) {
        this.avroEventReader = avroEventReader;
        this.notificationService = notificationService;
        this.publisher = publisher;
    }

    @KafkaListener(topics = TOPIC)
    public void onOrderEvent(byte[] message) {
        OrderEvent event = (OrderEvent) avroEventReader.read(TOPIC, message);
        notificationService.orderChanged(event);
        publisher.publishEvent(new OrderChanged(event.getOrderId()));
    }
}
