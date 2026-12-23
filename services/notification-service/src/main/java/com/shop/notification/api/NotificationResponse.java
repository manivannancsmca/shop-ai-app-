package com.shop.notification.api;

import com.shop.notification.domain.Notification;

import java.time.Instant;

public record NotificationResponse(Long id, String title, String text, Instant createdAt, boolean read) {

    public static NotificationResponse from(Notification notification) {
        return new NotificationResponse(notification.getId(), notification.getTitle(), notification.getText(),
                notification.getCreatedAt(), notification.isRead());
    }
}
