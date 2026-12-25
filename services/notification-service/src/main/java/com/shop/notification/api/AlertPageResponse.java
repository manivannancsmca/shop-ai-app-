package com.shop.notification.api;

import com.shop.notification.domain.Alert;
import org.springframework.data.domain.Page;

import java.util.List;

public record AlertPageResponse(List<AlertResponse> alerts, int page, int size, long total) {

    public static AlertPageResponse from(Page<Alert> result) {
        return new AlertPageResponse(result.getContent().stream().map(AlertResponse::from).toList(),
                result.getNumber(), result.getSize(), result.getTotalElements());
    }
}
