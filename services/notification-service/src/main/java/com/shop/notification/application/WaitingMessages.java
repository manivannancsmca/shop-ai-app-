package com.shop.notification.application;

/**
 * How far a service is with one part of a Kafka topic. Kafka numbers the messages: the service
 * handled all messages before "handled", and the next new message gets the number "end".
 */
public record WaitingMessages(String service, String topicPart, long handled, long end) {
}
