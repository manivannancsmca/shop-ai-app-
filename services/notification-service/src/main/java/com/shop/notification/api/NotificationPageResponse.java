package com.shop.notification.api;

import java.util.List;

/** "unread" is the small number next to the bell on the screen. */
public record NotificationPageResponse(List<NotificationResponse> notifications, long unread,
                                       int page, int size, long total) {
}
