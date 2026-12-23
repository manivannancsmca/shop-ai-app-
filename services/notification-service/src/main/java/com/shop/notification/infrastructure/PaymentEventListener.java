package com.shop.notification.infrastructure;

import com.shop.events.PaymentEvent;
import com.shop.notification.application.NotificationService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/** Only refunds are interesting here. For other payment results, order-service sends an order event. */
@Component
public class PaymentEventListener {

    private static final String TOPIC = "payment.events.v1";

    private final AvroEventReader avroEventReader;
    private final NotificationService notificationService;

    public PaymentEventListener(AvroEventReader avroEventReader, NotificationService notificationService) {
        this.avroEventReader = avroEventReader;
        this.notificationService = notificationService;
    }

    @KafkaListener(topics = TOPIC)
    public void onPaymentEvent(byte[] message) {
        PaymentEvent event = (PaymentEvent) avroEventReader.read(TOPIC, message);

        // Events from before phase 6 have no customer id
        if (event.getEventType().equals("RefundCompleted") && event.getCustomerId() != null) {
            notificationService.refundCompleted(event);
        }
    }
}
