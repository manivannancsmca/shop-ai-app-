package com.shop.notification.api;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/** For the order list of the admins. SecurityConfig allows only users with the role ADMIN. */
@RestController
@RequestMapping("/api/admin/live-orders")
public class AdminLiveOrderController {

    private final LiveMessages liveMessages;

    public AdminLiveOrderController(LiveMessages liveMessages) {
        this.liveMessages = liveMessages;
    }

    /** This answer stays open. LiveMessages sends the id of each order that changes, and the page loads the order itself. */
    @GetMapping(produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter watch(@AuthenticationPrincipal Jwt login, HttpServletResponse response) {
        response.setHeader("X-Accel-Buffering", "no"); // nginx would collect the events and send them late
        return liveMessages.openForAdmin(login.getSubject(), login.getExpiresAt());
    }
}
