package com.shop.cart.infrastructure;

import com.shop.cart.application.PriceDropSender;
import com.shop.cart.domain.ProductCopy;
import com.shop.events.WishlistEvent;
import io.confluent.kafka.serializers.KafkaAvroSerializer;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/** notification-service reads these events and writes the emails. */
@Component
public class KafkaPriceDropSender implements PriceDropSender {

    private static final String TOPIC = "wishlist.events.v1";

    private final KafkaTemplate<String, byte[]> kafkaTemplate;
    private final KafkaAvroSerializer avroSerializer;

    public KafkaPriceDropSender(KafkaTemplate<String, byte[]> kafkaTemplate, KafkaAvroSerializer avroSerializer) {
        this.kafkaTemplate = kafkaTemplate;
        this.avroSerializer = avroSerializer;
    }

    @Override
    public void send(String customerId, ProductCopy before, ProductCopy now) {
        // Not a random id: if we must send the same price drop again, notification-service sees that it knows it
        String name = "price-drop:" + customerId + ":" + now.id() + ":" + now.version();
        String eventId = UUID.nameUUIDFromBytes(name.getBytes(StandardCharsets.UTF_8)).toString();

        WishlistEvent event = new WishlistEvent(eventId, "PriceDropped", Instant.now(), customerId, now.id(), now.name(),
                before.price().setScale(4), now.price().setScale(4), now.currency()); // the schema says 4 decimals

        try {
            // Wait for the answer. Only then we know that Kafka has the event
            kafkaTemplate.send(TOPIC, customerId, avroSerializer.serialize(TOPIC, event)).get(5, TimeUnit.SECONDS);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("We stopped waiting for Kafka", exception);
        } catch (ExecutionException | TimeoutException exception) {
            throw new IllegalStateException("Kafka did not take the event", exception);
        }
    }
}
