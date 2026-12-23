package com.shop.payment.application;

import com.shop.events.PaymentEvent;
import com.shop.payment.domain.OutboxEvent;
import com.shop.payment.domain.Payment;
import io.confluent.kafka.serializers.KafkaAvroSerializer;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

/** Outbox pattern: saves the event in MySQL, in the same transaction as the payment. */
@Service
public class PaymentEventService {

    private static final String TOPIC = "payment.events.v1";

    private final OutboxEventRepository outboxEventRepository;
    private final KafkaAvroSerializer avroSerializer;

    public PaymentEventService(OutboxEventRepository outboxEventRepository, KafkaAvroSerializer avroSerializer) {
        this.outboxEventRepository = outboxEventRepository;
        this.avroSerializer = avroSerializer;
    }

    // MANDATORY = fail if the caller did not start a transaction
    @Transactional(propagation = Propagation.MANDATORY)
    public void saveEvent(String eventType, Payment payment) {
        String eventId = UUID.randomUUID().toString();
        Instant now = Instant.now();

        PaymentEvent event = new PaymentEvent(
                eventId, eventType, now, payment.getOrderId(), payment.getAmount(), payment.getCurrency(),
                payment.getCustomerId());
        byte[] avro = avroSerializer.serialize(TOPIC, event);

        outboxEventRepository.save(new OutboxEvent(
                eventId, "payment", payment.getOrderId().toString(), eventType, avro, now));
    }
}
