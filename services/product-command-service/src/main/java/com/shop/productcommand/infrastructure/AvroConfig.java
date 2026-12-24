package com.shop.productcommand.infrastructure;

import io.confluent.kafka.serializers.KafkaAvroDeserializer;
import io.confluent.kafka.serializers.KafkaAvroSerializer;
import io.confluent.kafka.serializers.subject.TopicRecordNameStrategy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Map;

@Configuration
public class AvroConfig {

    /**
     * Turns an event into Avro bytes.
     * The first time, it also saves our schema in Schema Registry. If the schema changed
     * in a way that would break other applications, Schema Registry refuses it.
     */
    @Bean
    public KafkaAvroSerializer avroSerializer(@Value("${schema-registry.url}") String url) {
        KafkaAvroSerializer serializer = new KafkaAvroSerializer();
        serializer.configure(Map.of(
                "schema.registry.url", url,
                // One topic can carry more than one kind of event later
                "value.subject.name.strategy", TopicRecordNameStrategy.class.getName()), false);
        return serializer;
    }

    /**
     * Turns Avro bytes back into a Java object.
     * Each message starts with a schema number. The deserializer uses it to get
     * the schema from Schema Registry, and then remembers that schema.
     */
    @Bean
    public KafkaAvroDeserializer avroDeserializer(@Value("${schema-registry.url}") String url) {
        KafkaAvroDeserializer deserializer = new KafkaAvroDeserializer();
        deserializer.configure(Map.of(
                "schema.registry.url", url,
                "value.subject.name.strategy", TopicRecordNameStrategy.class.getName(),
                // Give us our own event classes, not a general Avro object
                "specific.avro.reader", true), false);
        return deserializer;
    }
}
