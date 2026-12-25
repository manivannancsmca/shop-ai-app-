package com.shop.order.infrastructure;

import com.shop.events.InventoryEvent;
import com.shop.order.application.OrderSagaService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/** Order saga: reacts to the answers of inventory-service. */
@Component
public class InventoryEventListener {

    private static final String TOPIC = "inventory.events.v1";

    private final AvroEventReader avroEventReader;
    private final OrderSagaService orderSagaService;

    public InventoryEventListener(AvroEventReader avroEventReader, OrderSagaService orderSagaService) {
        this.avroEventReader = avroEventReader;
        this.orderSagaService = orderSagaService;
    }

    @KafkaListener(topics = TOPIC)
    public void onInventoryEvent(byte[] message) {
        InventoryEvent event = (InventoryEvent) avroEventReader.read(TOPIC, message);

        if (event.getEventType().equals("StockReserved")) {
            orderSagaService.stockReserved(event);
        } else if (event.getEventType().equals("StockRejected")) {
            orderSagaService.stockRejected(event);
        } else if (event.getEventType().equals("StockReleased")) {
            orderSagaService.stockReleased(event);
        }
    }
}
