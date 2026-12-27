package com.shop.notification.api;

import com.shop.notification.domain.SupportRequest;
import com.shop.notification.domain.SupportStatus;

import java.time.Instant;
import java.util.List;

/**
 * "answer" is null as long as nobody answered. "firstId" is null for the first question of a conversation.
 * "followUps" is what the customer wrote later. It is only in the list of the customer, and empty everywhere else.
 */
public record SupportRequestResponse(Long id, String number, String customerId, String text, String kadaiAnswer,
                                     SupportStatus status, String answer, Instant createdAt, Instant answeredAt,
                                     Long firstId, List<SupportRequestResponse> followUps) {

    public static SupportRequestResponse from(SupportRequest request) {
        return from(request, List.of());
    }

    public static SupportRequestResponse from(SupportRequest request, List<SupportRequest> followUps) {
        return new SupportRequestResponse(request.getId(), request.getNumber(), request.getCustomerId(),
                request.getText(), request.getKadaiAnswer(), request.getStatus(), request.getAnswer(),
                request.getCreatedAt(), request.getAnsweredAt(), request.getFirstId(),
                followUps.stream().map(SupportRequestResponse::from).toList());
    }
}
