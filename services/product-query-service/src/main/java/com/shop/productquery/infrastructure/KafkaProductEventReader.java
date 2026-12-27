package com.shop.productquery.infrastructure;

import com.shop.productquery.application.ProductEventReader;
import org.apache.kafka.clients.admin.Admin;
import org.apache.kafka.clients.admin.ListOffsetsResult.ListOffsetsResultInfo;
import org.apache.kafka.clients.admin.OffsetSpec;
import org.apache.kafka.clients.consumer.OffsetAndMetadata;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.TopicPartitionInfo;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.config.KafkaListenerEndpointRegistry;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * Kafka remembers for each group of readers which event it read last. This number is the "offset".
 * If we set it to 0, Kafka sends all events again. The other services have their own numbers, so they notice nothing.
 */
@Component
public class KafkaProductEventReader implements ProductEventReader {

    private final KafkaAdmin kafkaAdmin;
    private final KafkaListenerEndpointRegistry listeners;
    private final String group;

    public KafkaProductEventReader(KafkaAdmin kafkaAdmin, KafkaListenerEndpointRegistry listeners,
                                   @Value("${spring.kafka.consumer.group-id}") String group) {
        this.kafkaAdmin = kafkaAdmin;
        this.listeners = listeners;
        this.group = group;
    }

    @Override
    public void readAllAgain() {
        listeners.stop(); // Kafka changes the offsets only while nobody is reading
        try (Admin admin = Admin.create(kafkaAdmin.getConfigurationProperties())) {
            Map<TopicPartition, OffsetAndMetadata> start = new HashMap<>();
            for (TopicPartition partition : findLastOffsets(admin).keySet()) {
                start.put(partition, new OffsetAndMetadata(0));
            }
            admin.alterConsumerGroupOffsets(group, start).all().get(10, TimeUnit.SECONDS);
        } catch (Exception exception) {
            throw new IllegalStateException("Kafka cannot send the product events again", exception);
        } finally {
            listeners.start();
        }
    }

    @Override
    public boolean hasReadAll() {
        try (Admin admin = Admin.create(kafkaAdmin.getConfigurationProperties())) {
            Map<TopicPartition, OffsetAndMetadata> read =
                    admin.listConsumerGroupOffsets(group).partitionsToOffsetAndMetadata().get(10, TimeUnit.SECONDS);

            for (Map.Entry<TopicPartition, ListOffsetsResultInfo> last : findLastOffsets(admin).entrySet()) {
                OffsetAndMetadata ours = read.get(last.getKey());
                if (ours == null || ours.offset() < last.getValue().offset()) {
                    return false;
                }
            }
            return true;
        } catch (Exception exception) {
            throw new IllegalStateException("Kafka does not say which product events we have read", exception);
        }
    }

    /** The topic has some partitions, and each one has its own offsets. */
    private Map<TopicPartition, ListOffsetsResultInfo> findLastOffsets(Admin admin) throws Exception {
        Map<TopicPartition, OffsetSpec> question = new HashMap<>();
        for (TopicPartitionInfo partition : admin.describeTopics(List.of(ProductEventListener.TOPIC))
                .allTopicNames().get(10, TimeUnit.SECONDS).get(ProductEventListener.TOPIC).partitions()) {
            question.put(new TopicPartition(ProductEventListener.TOPIC, partition.partition()), OffsetSpec.latest());
        }
        return admin.listOffsets(question).all().get(10, TimeUnit.SECONDS);
    }
}
