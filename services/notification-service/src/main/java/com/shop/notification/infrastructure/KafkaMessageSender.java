package com.shop.notification.infrastructure;

import com.shop.notification.application.MessageSender;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Component
public class KafkaMessageSender implements MessageSender {

    private final KafkaTemplate<String, byte[]> kafkaTemplate;

    public KafkaMessageSender(KafkaTemplate<String, byte[]> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    @Override
    public void send(String topic, String key, byte[] payload) {
        try {
            // The same key as before, so the message comes to the same partition as the others of this order
            kafkaTemplate.send(topic, key, payload).get(5, TimeUnit.SECONDS);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("We stopped waiting for Kafka", exception);
        } catch (ExecutionException | TimeoutException exception) {
            throw new IllegalStateException("Kafka did not take the message", exception);
        }
    }
}
