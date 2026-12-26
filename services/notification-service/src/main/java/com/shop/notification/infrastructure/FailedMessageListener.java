package com.shop.notification.infrastructure;

import com.shop.notification.application.FailedMessageRepository;
import com.shop.notification.domain.FailedMessage;
import io.confluent.kafka.serializers.KafkaAvroDeserializer;
import org.apache.avro.generic.GenericRecord;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.header.Header;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Map;

/** Reads the dead-letter topics of all services, and saves each message for the admin. */
@Component
public class FailedMessageListener {

    private static final int MAX_PROBLEM = 500; // letters, like the column in the database

    private final FailedMessageRepository failedMessageRepository;
    private final KafkaAvroDeserializer anyEventDeserializer;

    public FailedMessageListener(FailedMessageRepository failedMessageRepository,
                                 @Value("${schema-registry.url}") String schemaRegistryUrl) {
        this.failedMessageRepository = failedMessageRepository;
        // AvroConfig reads events into our own classes. Here we get events of all services,
        // and we do not have a class for each of them. So this one makes general Avro objects.
        this.anyEventDeserializer = new KafkaAvroDeserializer();
        this.anyEventDeserializer.configure(Map.of("schema.registry.url", schemaRegistryUrl), false);
    }

    // Its own group with "earliest": the first time, we also want the messages that failed before
    @KafkaListener(groupId = "notification-service-failed-messages", properties = "auto.offset.reset=earliest",
            topics = {"product.events.v1-dlt", "order.events.v1-dlt", "inventory.events.v1-dlt",
                    "payment.events.v1-dlt", "ai.usage.v1-dlt",
                    "customer.events.v1-dlt", "wishlist.events.v1-dlt"})
    public void onFailedMessage(ConsumerRecord<String, byte[]> message) {
        if (failedMessageRepository.existsByDeadLetterTopicAndPartitionNumberAndMessageOffset(
                message.topic(), message.partition(), message.offset())) {
            return; // Kafka can deliver a message twice
        }
        failedMessageRepository.save(new FailedMessage(
                message.topic(), message.partition(), message.offset(),
                message.topic().replace("-dlt", ""), message.key(), message.value(),
                findEventType(message),
                readHeader(message, KafkaHeaders.DLT_ORIGINAL_CONSUMER_GROUP),
                findProblem(message), Instant.ofEpochMilli(message.timestamp())));
    }

    private String findEventType(ConsumerRecord<String, byte[]> message) {
        try {
            GenericRecord event = (GenericRecord) anyEventDeserializer.deserialize(message.topic(), message.value());
            // The AI events have no field "eventType", so we take the name of their schema
            return event.hasField("eventType") ? event.get("eventType").toString() : event.getSchema().getName();
        } catch (RuntimeException exception) {
            return "Unknown"; // perhaps this is why it failed. We save it anyway
        }
    }

    /** The last "Caused by" is the real reason. The lines before only say that a listener failed. */
    private String findProblem(ConsumerRecord<String, byte[]> message) {
        String problem = readHeader(message, KafkaHeaders.DLT_EXCEPTION_MESSAGE);
        for (String line : readHeader(message, KafkaHeaders.DLT_EXCEPTION_STACKTRACE).split("\\R")) {
            if (line.startsWith("Caused by: ")) {
                problem = line.substring("Caused by: ".length());
            }
        }
        return problem.substring(0, Math.min(MAX_PROBLEM, problem.length()));
    }

    private String readHeader(ConsumerRecord<String, byte[]> message, String name) {
        Header header = message.headers().lastHeader(name);
        return header == null ? "Unknown" : new String(header.value(), StandardCharsets.UTF_8);
    }
}
