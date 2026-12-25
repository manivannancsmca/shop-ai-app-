package com.shop.notification.api;

import com.shop.notification.domain.FailedMessage;
import org.springframework.data.domain.Page;

import java.util.List;

public record FailedMessagePageResponse(List<FailedMessageResponse> messages, int page, int size, long total) {

    public static FailedMessagePageResponse from(Page<FailedMessage> result) {
        return new FailedMessagePageResponse(result.getContent().stream().map(FailedMessageResponse::from).toList(),
                result.getNumber(), result.getSize(), result.getTotalElements());
    }
}
