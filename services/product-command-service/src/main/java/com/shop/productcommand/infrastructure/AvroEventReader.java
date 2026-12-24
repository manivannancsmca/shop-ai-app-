package com.shop.productcommand.infrastructure;

import io.confluent.kafka.serializers.KafkaAvroDeserializer;
import org.springframework.stereotype.Component;

/** Turns the bytes of a Kafka message into an event object. */
@Component
public class AvroEventReader {

    private final KafkaAvroDeserializer avroDeserializer;

    public AvroEventReader(KafkaAvroDeserializer avroDeserializer) {
        this.avroDeserializer = avroDeserializer;
    }

    public Object read(String topic, byte[] message) {
        // An Avro message always starts with a 0 byte and then 4 bytes for the schema number
        if (message.length < 5 || message[0] != 0) {
            throw new IllegalArgumentException("This message is not an Avro event");
        }
        return avroDeserializer.deserialize(topic, message);
    }
}
