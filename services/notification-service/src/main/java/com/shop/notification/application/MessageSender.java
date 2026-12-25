package com.shop.notification.application;

/** Sends a message to Kafka. */
public interface MessageSender {

    /** Waits until Kafka has the message, and throws an exception if that does not work. */
    void send(String topic, String key, byte[] payload);
}
