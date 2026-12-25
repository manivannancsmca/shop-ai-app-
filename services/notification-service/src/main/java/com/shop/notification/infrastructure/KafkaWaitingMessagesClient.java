package com.shop.notification.infrastructure;

import com.shop.notification.application.WaitingMessages;
import com.shop.notification.application.WaitingMessagesClient;
import org.apache.kafka.clients.admin.Admin;
import org.apache.kafka.clients.admin.AdminClientConfig;
import org.apache.kafka.clients.admin.GroupListing;
import org.apache.kafka.clients.admin.ListConsumerGroupOffsetsSpec;
import org.apache.kafka.clients.admin.ListGroupsOptions;
import org.apache.kafka.clients.admin.OffsetSpec;
import org.apache.kafka.clients.admin.TopicDescription;
import org.apache.kafka.clients.consumer.OffsetAndMetadata;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.TopicPartitionInfo;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutionException;

/** Each of our services has a consumer group in Kafka, with the name of the service. */
@Component
public class KafkaWaitingMessagesClient implements WaitingMessagesClient {

    private final Map<String, Object> settings;

    public KafkaWaitingMessagesClient(KafkaAdmin kafkaAdmin) {
        settings = new HashMap<>(kafkaAdmin.getConfigurationProperties());
        // If Kafka is down, do not stop the other checks for a minute (milliseconds)
        settings.put(AdminClientConfig.REQUEST_TIMEOUT_MS_CONFIG, 3000);
        settings.put(AdminClientConfig.DEFAULT_API_TIMEOUT_MS_CONFIG, 5000);
    }

    @Override
    public List<WaitingMessages> readAll() {
        try (Admin admin = Admin.create(settings)) {
            Map<String, ListConsumerGroupOffsetsSpec> groups = new HashMap<>();
            for (GroupListing group : admin.listGroups(ListGroupsOptions.forConsumerGroups()).all().get()) {
                groups.put(group.groupId(), new ListConsumerGroupOffsetsSpec());
            }

            List<WaitingMessages> result = new ArrayList<>();
            for (var group : admin.listConsumerGroupOffsets(groups).all().get().entrySet()) {
                result.addAll(readGroup(admin, group.getKey(), group.getValue()));
            }
            return result;
        } catch (ExecutionException exception) {
            throw new IllegalStateException("Kafka does not answer: " + exception.getMessage(), exception);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("The application stops", exception);
        }
    }

    /**
     * A topic has some parts (partitions). Kafka knows no number for a part from which the service
     * read nothing until now. There, all messages from the first one are still waiting.
     */
    private List<WaitingMessages> readGroup(Admin admin, String service, Map<TopicPartition, OffsetAndMetadata> handled)
            throws ExecutionException, InterruptedException {
        Set<String> topics = new HashSet<>();
        handled.keySet().forEach(part -> topics.add(part.topic()));

        Map<TopicPartition, OffsetSpec> first = new HashMap<>();
        Map<TopicPartition, OffsetSpec> end = new HashMap<>();
        for (TopicDescription topic : admin.describeTopics(topics).allTopicNames().get().values()) {
            for (TopicPartitionInfo info : topic.partitions()) {
                TopicPartition part = new TopicPartition(topic.name(), info.partition());
                first.put(part, OffsetSpec.earliest());
                end.put(part, OffsetSpec.latest());
            }
        }
        var firstNumbers = admin.listOffsets(first).all().get();
        var endNumbers = admin.listOffsets(end).all().get();

        List<WaitingMessages> result = new ArrayList<>();
        for (TopicPartition part : end.keySet()) {
            OffsetAndMetadata offset = handled.get(part);
            long next = offset == null ? firstNumbers.get(part).offset() : offset.offset();
            result.add(new WaitingMessages(service, part.toString(), next, endNumbers.get(part).offset()));
        }
        return result;
    }
}
