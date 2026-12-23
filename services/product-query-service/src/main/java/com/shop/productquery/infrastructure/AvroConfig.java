package com.shop.productquery.infrastructure;

import io.confluent.kafka.serializers.KafkaAvroDeserializer;
import io.confluent.kafka.serializers.subject.TopicRecordNameStrategy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Map;

@Configuration
public class AvroConfig {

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
                // Give us our ProductEvent class, not a general Avro object
                "specific.avro.reader", true), false);
        return deserializer;
    }
}
