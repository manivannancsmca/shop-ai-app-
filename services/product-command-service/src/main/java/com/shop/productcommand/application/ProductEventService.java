package com.shop.productcommand.application;

import com.shop.events.ProductEvent;
import com.shop.productcommand.domain.OutboxEvent;
import com.shop.productcommand.domain.Product;
import io.confluent.kafka.serializers.KafkaAvroSerializer;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.RoundingMode;
import java.time.Instant;
import java.util.UUID;

/**
 * Outbox pattern.
 * We do not send to Kafka here. We save the event in MySQL, in the same transaction
 * as the product. So both are saved, or neither is. Debezium sends it to Kafka later.
 */
@Service
public class ProductEventService {

    private static final String TOPIC = "product.events.v1";

    private final OutboxEventRepository outboxEventRepository;
    private final KafkaAvroSerializer avroSerializer;

    public ProductEventService(OutboxEventRepository outboxEventRepository, KafkaAvroSerializer avroSerializer) {
        this.outboxEventRepository = outboxEventRepository;
        this.avroSerializer = avroSerializer;
    }

    // MANDATORY = fail if the caller did not start a transaction
    @Transactional(propagation = Propagation.MANDATORY)
    public void saveEvent(String eventType, Product product) {
        String eventId = UUID.randomUUID().toString();
        Instant now = Instant.now();

        ProductEvent event = new ProductEvent(
                eventId,
                eventType,
                now,
                product.getId(),
                product.getVersion(),
                product.getSku(),
                product.getName(),
                product.getDescription(),
                product.getBrand(),
                product.getCategory().getName(),
                product.getPrice().setScale(4, RoundingMode.UNNECESSARY), // the schema says 4 decimals
                product.getCurrency(),
                product.getStatus().name(),
                product.getAttributes(),
                product.getPhotoId());

        // ProductEvent is created from src/main/avro/ProductEvent.avsc
        byte[] avro = avroSerializer.serialize(TOPIC, event);

        outboxEventRepository.save(new OutboxEvent(
                eventId, "product", product.getId().toString(), eventType, avro, now, CurrentTrace.get()));
    }
}
