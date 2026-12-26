package com.shop.payment.infrastructure;

import com.shop.events.CustomerEvent;
import com.shop.payment.application.SearchQueue;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.List;

/** A new name or email must come into the search of the payments, and the data of a deleted account must go away. */
@Component
public class CustomerEventListener {

    private static final String TOPIC = "customer.events.v1";
    private static final List<String> IMPORTANT = List.of("CustomerChanged", "CustomerDeleted");

    private final AvroEventReader avroEventReader;
    private final SearchQueue searchQueue;

    public CustomerEventListener(AvroEventReader avroEventReader, SearchQueue searchQueue) {
        this.avroEventReader = avroEventReader;
        this.searchQueue = searchQueue;
    }

    /** Kafka can deliver an event twice. Copying twice does no harm, so we do not remember the event. */
    @KafkaListener(topics = TOPIC)
    public void onCustomerEvent(byte[] message) {
        CustomerEvent event = (CustomerEvent) avroEventReader.read(TOPIC, message);
        if (IMPORTANT.contains(event.getEventType())) {
            searchQueue.addAllOfCustomer(event.getCustomerId());
        }
    }
}
