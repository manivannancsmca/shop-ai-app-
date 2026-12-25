package com.shop.notification.api;

import com.shop.notification.domain.Alert;

import java.time.Instant;

/** "endedAt" is null as long as the problem is there. "page" is the page of the website that helps. */
public record AlertResponse(Long id, String title, String text, String page, Instant startedAt, Instant endedAt) {

    public static AlertResponse from(Alert alert) {
        return new AlertResponse(alert.getId(), alert.getKind().getTitle(), alert.getText(),
                alert.getKind().getPage(), alert.getStartedAt(), alert.getEndedAt());
    }
}
