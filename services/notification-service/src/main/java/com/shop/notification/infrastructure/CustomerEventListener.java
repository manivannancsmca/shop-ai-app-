package com.shop.notification.infrastructure;

import com.shop.events.CustomerEvent;
import com.shop.notification.application.CustomerDataService;
import com.shop.notification.application.NotificationService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/** Deletes the data of a customer who deleted the account, and sends emails about a new password or address. */
@Component
public class CustomerEventListener {

    private static final String TOPIC = "customer.events.v1";

    private final AvroEventReader avroEventReader;
    private final CustomerDataService customerDataService;
    private final NotificationService notificationService;

    public CustomerEventListener(AvroEventReader avroEventReader, CustomerDataService customerDataService,
                                 NotificationService notificationService) {
        this.avroEventReader = avroEventReader;
        this.customerDataService = customerDataService;
        this.notificationService = notificationService;
    }

    @KafkaListener(topics = TOPIC)
    public void onCustomerEvent(byte[] message) {
        CustomerEvent event = (CustomerEvent) avroEventReader.read(TOPIC, message);
        switch (event.getEventType()) {
            case "CustomerDeleted" -> customerDataService.deletePersonalData(event.getCustomerId());
            case "PasswordChanged" -> notificationService.passwordChanged(event);
            case "EmailChangeRequested" -> notificationService.emailChangeRequested(event);
            default -> {
                // a new kind of event that we do not know yet
            }
        }
    }
}
