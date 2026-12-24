package com.shop.inventory.infrastructure;

import com.shop.events.OrderEvent;
import com.shop.inventory.application.ReservationService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/** Order saga: reacts to what happens in order-service. */
@Component
public class OrderEventListener {

    private static final String TOPIC = "order.events.v1";

    private final AvroEventReader avroEventReader;
    private final ReservationService reservationService;

    public OrderEventListener(AvroEventReader avroEventReader, ReservationService reservationService) {
        this.avroEventReader = avroEventReader;
        this.reservationService = reservationService;
    }

    @KafkaListener(topics = TOPIC)
    public void onOrderEvent(byte[] message) {
        OrderEvent event = (OrderEvent) avroEventReader.read(TOPIC, message);

        if (event.getEventType().equals("OrderPlaced")) {
            reservationService.reserveStock(event);
        } else if (event.getEventType().equals("OrderConfirmed")) {
            reservationService.commitStock(event);
        } else if (event.getEventType().equals("OrderCancelled")) {
            reservationService.releaseStock(event);
        } else if (event.getEventType().equals("OrderShipped")) {
            reservationService.shipStock(event);
        } else if (event.getEventType().equals("ReturnReceived")) {
            reservationService.takeBackStock(event);
        }
        // Other order events are not interesting for us
    }
}
