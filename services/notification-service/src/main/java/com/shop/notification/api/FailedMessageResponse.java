package com.shop.notification.api;

import com.shop.notification.domain.FailedMessage;
import com.shop.notification.domain.FailedMessageStatus;

import java.time.Instant;

/** Without the message itself, because it can contain texts of customers. "key" is for example the order id. */
public record FailedMessageResponse(Long id, String topic, String key, String eventType, String service,
                                    String problem, Instant failedAt, FailedMessageStatus status) {

    public static FailedMessageResponse from(FailedMessage message) {
        return new FailedMessageResponse(message.getId(), message.getTopic(), message.getMessageKey(),
                message.getEventType(), message.getService(), message.getProblem(), message.getFailedAt(),
                message.getStatus());
    }
}
