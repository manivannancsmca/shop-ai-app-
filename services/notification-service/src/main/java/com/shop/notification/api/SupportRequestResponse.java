package com.shop.notification.api;

import com.shop.notification.domain.SupportRequest;
import com.shop.notification.domain.SupportStatus;

import java.time.Instant;

/** "answer" is null as long as nobody answered. */
public record SupportRequestResponse(Long id, String number, String customerId, String text, String kadaiAnswer,
                                     SupportStatus status, String answer, Instant createdAt, Instant answeredAt) {

    public static SupportRequestResponse from(SupportRequest request) {
        return new SupportRequestResponse(request.getId(), request.getNumber(), request.getCustomerId(),
                request.getText(), request.getKadaiAnswer(), request.getStatus(), request.getAnswer(),
                request.getCreatedAt(), request.getAnsweredAt());
    }
}
