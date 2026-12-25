package com.shop.notification.api;

import com.shop.notification.domain.SupportRequest;
import org.springframework.data.domain.Page;

import java.util.List;

public record SupportRequestPageResponse(List<SupportRequestResponse> requests, int page, int size, long total) {

    public static SupportRequestPageResponse from(Page<SupportRequest> result) {
        return new SupportRequestPageResponse(result.getContent().stream().map(SupportRequestResponse::from).toList(),
                result.getNumber(), result.getSize(), result.getTotalElements());
    }
}
