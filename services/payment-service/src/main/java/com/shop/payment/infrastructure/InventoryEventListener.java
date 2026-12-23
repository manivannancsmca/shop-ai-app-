package com.shop.payment.infrastructure;

import com.shop.events.InventoryEvent;
import com.shop.payment.application.PaymentUpdateService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/** Order saga: when the stock is reserved, the customer can pay. */
@Component
public class InventoryEventListener {

    private static final String TOPIC = "inventory.events.v1";

    private final AvroEventReader avroEventReader;
    private final PaymentUpdateService paymentUpdateService;

    public InventoryEventListener(AvroEventReader avroEventReader, PaymentUpdateService paymentUpdateService) {
        this.avroEventReader = avroEventReader;
        this.paymentUpdateService = paymentUpdateService;
    }

    @KafkaListener(topics = TOPIC)
    public void onInventoryEvent(byte[] message) {
        InventoryEvent event = (InventoryEvent) avroEventReader.read(TOPIC, message);

        // Events from before phase 3 have no customer id. Those orders were cancelled long ago.
        if (event.getEventType().equals("StockReserved") && event.getCustomerId() != null) {
            paymentUpdateService.stockReserved(event);
        }
    }
}
