package com.shop.identity.application;

import com.shop.events.CustomerEvent;
import com.shop.identity.domain.OutboxEvent;
import io.confluent.kafka.serializers.KafkaAvroSerializer;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

/**
 * Outbox pattern, the same as in order-service.
 * The event is saved in the same transaction as the change. So both are saved, or neither is.
 */
@Service
public class CustomerEventService {

    private static final String TOPIC = "customer.events.v1";

    private final OutboxEventRepository outboxEventRepository;
    private final KafkaAvroSerializer avroSerializer;

    public CustomerEventService(OutboxEventRepository outboxEventRepository, KafkaAvroSerializer avroSerializer) {
        this.outboxEventRepository = outboxEventRepository;
        this.avroSerializer = avroSerializer;
    }

    // MANDATORY = fail if the caller did not start a transaction
    @Transactional(propagation = Propagation.MANDATORY)
    public void customerDeleted(String customerId) {
        String eventId = UUID.randomUUID().toString();
        Instant now = Instant.now();
        CustomerEvent event = new CustomerEvent(eventId, "CustomerDeleted", now, customerId);

        outboxEventRepository.save(new OutboxEvent(eventId, "customer", customerId, event.getEventType(),
                avroSerializer.serialize(TOPIC, event), now, CurrentTrace.get()));
    }
}
