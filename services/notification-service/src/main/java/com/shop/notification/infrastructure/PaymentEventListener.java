package com.shop.notification.infrastructure;

import com.shop.events.PaymentEvent;
import com.shop.notification.application.AlertService;
import com.shop.notification.application.NotificationService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/** Only refunds and payments that came too late are interesting here. For other payment results, order-service sends an order event. */
@Component
public class PaymentEventListener {

    private static final String TOPIC = "payment.events.v1";

    private final AvroEventReader avroEventReader;
    private final NotificationService notificationService;
    private final AlertService alertService;

    public PaymentEventListener(AvroEventReader avroEventReader, NotificationService notificationService,
                                AlertService alertService) {
        this.avroEventReader = avroEventReader;
        this.notificationService = notificationService;
        this.alertService = alertService;
    }

    @KafkaListener(topics = TOPIC)
    public void onPaymentEvent(byte[] message) {
        PaymentEvent event = (PaymentEvent) avroEventReader.read(TOPIC, message);

        if (event.getEventType().equals("PaidTooLate")) {
            alertService.paidTooLate(event.getOrderId());
        } else if (event.getEventType().equals("RefundCompleted")) {
            alertService.refunded(event.getOrderId());
            // Events from before phase 6 have no customer id
            if (event.getCustomerId() != null) {
                notificationService.refundCompleted(event);
            }
        }
    }
}
