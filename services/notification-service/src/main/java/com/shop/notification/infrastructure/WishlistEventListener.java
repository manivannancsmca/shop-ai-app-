package com.shop.notification.infrastructure;

import com.shop.events.WishlistEvent;
import com.shop.notification.application.NotificationService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/** A product on a wishlist is cheaper now: tell the customer. */
@Component
public class WishlistEventListener {

    private static final String TOPIC = "wishlist.events.v1";

    private final AvroEventReader avroEventReader;
    private final NotificationService notificationService;

    public WishlistEventListener(AvroEventReader avroEventReader, NotificationService notificationService) {
        this.avroEventReader = avroEventReader;
        this.notificationService = notificationService;
    }

    @KafkaListener(topics = TOPIC)
    public void onWishlistEvent(byte[] message) {
        WishlistEvent event = (WishlistEvent) avroEventReader.read(TOPIC, message);
        if (event.getEventType().equals("PriceDropped")) {
            notificationService.priceDropped(event);
        }
    }
}
