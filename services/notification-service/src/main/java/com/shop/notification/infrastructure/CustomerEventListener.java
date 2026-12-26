package com.shop.notification.infrastructure;

import com.shop.events.CustomerEvent;
import com.shop.notification.application.CustomerDataService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/** A customer deleted the account: delete the emails, messages and questions. */
@Component
public class CustomerEventListener {

    private static final String TOPIC = "customer.events.v1";

    private final AvroEventReader avroEventReader;
    private final CustomerDataService customerDataService;

    public CustomerEventListener(AvroEventReader avroEventReader, CustomerDataService customerDataService) {
        this.avroEventReader = avroEventReader;
        this.customerDataService = customerDataService;
    }

    /** Kafka can deliver an event twice. Deleting twice does no harm, so we do not remember the event. */
    @KafkaListener(topics = TOPIC)
    public void onCustomerEvent(byte[] message) {
        CustomerEvent event = (CustomerEvent) avroEventReader.read(TOPIC, message);
        if (event.getEventType().equals("CustomerDeleted")) {
            customerDataService.deletePersonalData(event.getCustomerId());
        }
    }
}
