package com.shop.order.infrastructure;

import com.shop.events.PaymentEvent;
import com.shop.order.application.OrderSagaService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/** Order saga: reacts to what happens in payment-service. */
@Component
public class PaymentEventListener {

    private static final String TOPIC = "payment.events.v1";

    private final AvroEventReader avroEventReader;
    private final OrderSagaService orderSagaService;

    public PaymentEventListener(AvroEventReader avroEventReader, OrderSagaService orderSagaService) {
        this.avroEventReader = avroEventReader;
        this.orderSagaService = orderSagaService;
    }

    @KafkaListener(topics = TOPIC)
    public void onPaymentEvent(byte[] message) {
        PaymentEvent event = (PaymentEvent) avroEventReader.read(TOPIC, message);

        if (event.getEventType().equals("PaymentCompleted")) {
            orderSagaService.paymentCompleted(event);
        } else if (event.getEventType().equals("PaymentFailed")) {
            orderSagaService.paymentFailed(event);
        } else if (event.getEventType().equals("RefundCompleted")) {
            orderSagaService.refundCompleted(event);
        } else if (event.getEventType().equals("PaidTooLate")) {
            orderSagaService.paidTooLate(event);
        }
    }
}
