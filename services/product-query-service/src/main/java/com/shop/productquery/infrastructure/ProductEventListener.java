package com.shop.productquery.infrastructure;

import com.shop.events.ProductEvent;
import com.shop.productquery.application.ProductIndexService;
import io.confluent.kafka.serializers.KafkaAvroDeserializer;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/** Receives product events from Kafka. This is where the two applications meet. */
@Component
public class ProductEventListener {

    private static final String TOPIC = "product.events.v1";

    private final ProductIndexService productIndexService;
    private final KafkaAvroDeserializer avroDeserializer;

    public ProductEventListener(ProductIndexService productIndexService, KafkaAvroDeserializer avroDeserializer) {
        this.productIndexService = productIndexService;
        this.avroDeserializer = avroDeserializer;
    }

    @KafkaListener(topics = TOPIC)
    public void onProductEvent(byte[] avro) {
        checkIsAvro(avro);

        // ProductEvent is created from src/main/avro/ProductEvent.avsc
        ProductEvent event = (ProductEvent) avroDeserializer.deserialize(TOPIC, avro);
        productIndexService.apply(event);
    }

    /** A message with a schema number always starts with a 0 byte and then 4 bytes for the number. */
    private void checkIsAvro(byte[] message) {
        if (message.length < 5 || message[0] != 0) {
            throw new IllegalArgumentException("This message is not an Avro event");
        }
    }
}
