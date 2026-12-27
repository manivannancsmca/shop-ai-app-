package com.shop.notification.api;

import com.shop.notification.domain.SupportRequest;
import org.springframework.data.domain.Page;

import java.util.List;

public record SupportRequestPageResponse(List<SupportRequestResponse> requests, int page, int size, long total) {

    public static SupportRequestPageResponse from(Page<SupportRequest> result) {
        return from(result, List.of());
    }

    /** Puts each follow-up question below its first question. */
    public static SupportRequestPageResponse from(Page<SupportRequest> result, List<SupportRequest> followUps) {
        List<SupportRequestResponse> requests = result.getContent().stream()
                .map(first -> SupportRequestResponse.from(first, followUps.stream()
                        .filter(followUp -> followUp.getFirstId().equals(first.getId())).toList()))
                .toList();
        return new SupportRequestPageResponse(requests,
                result.getNumber(), result.getSize(), result.getTotalElements());
    }
}
