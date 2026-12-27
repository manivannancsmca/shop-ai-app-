package com.shop.notification.api;

import com.shop.notification.application.NotificationService;
import com.shop.notification.domain.Notification;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;

/** The messages of the customer who is logged in. */
@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;
    private final LiveMessages liveMessages;

    public NotificationController(NotificationService notificationService, LiveMessages liveMessages) {
        this.notificationService = notificationService;
        this.liveMessages = liveMessages;
    }

    @GetMapping
    public NotificationPageResponse list(@AuthenticationPrincipal Jwt login,
                                         @RequestParam(defaultValue = "0") @Min(0) int page,
                                         @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        String customerId = login.getSubject();
        Page<Notification> result = notificationService.list(customerId, page, size);
        List<NotificationResponse> notifications =
                result.getContent().stream().map(NotificationResponse::from).toList();
        return new NotificationPageResponse(notifications, notificationService.countUnread(customerId),
                page, size, result.getTotalElements());
    }

    /** This answer stays open. LiveMessages sends each new message through it. */
    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter watch(@AuthenticationPrincipal Jwt login, HttpServletResponse response) {
        response.setHeader("X-Accel-Buffering", "no"); // nginx would collect the events and send them late
        return liveMessages.open(login.getSubject(), login.getExpiresAt());
    }

    @PostMapping("/{id}/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void markRead(@AuthenticationPrincipal Jwt login, @PathVariable Long id) {
        notificationService.markRead(login.getSubject(), id);
    }
}
