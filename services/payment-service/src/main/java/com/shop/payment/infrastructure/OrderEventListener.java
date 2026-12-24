package com.shop.payment.infrastructure;

import com.shop.events.OrderEvent;
import com.shop.payment.application.PaymentUpdateService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/** Order saga: when an order is cancelled, stop the payment or send the money back. The same for a returned product. */
@Component
public class OrderEventListener {

    private static final String TOPIC = "order.events.v1";

    private final AvroEventReader avroEventReader;
    private final PaymentUpdateService paymentUpdateService;

    public OrderEventListener(AvroEventReader avroEventReader, PaymentUpdateService paymentUpdateService) {
        this.avroEventReader = avroEventReader;
        this.paymentUpdateService = paymentUpdateService;
    }

    @KafkaListener(topics = TOPIC)
    public void onOrderEvent(byte[] message) {
        OrderEvent event = (OrderEvent) avroEventReader.read(TOPIC, message);

        if (event.getEventType().equals("OrderCancelled")) {
            paymentUpdateService.orderCancelled(event);
        } else if (event.getEventType().equals("ReturnReceived")) {
            paymentUpdateService.returnReceived(event);
        }
    }
}
