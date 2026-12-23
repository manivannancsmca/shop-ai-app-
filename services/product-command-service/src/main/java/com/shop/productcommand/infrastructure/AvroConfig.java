package com.shop.productcommand.infrastructure;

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
}
