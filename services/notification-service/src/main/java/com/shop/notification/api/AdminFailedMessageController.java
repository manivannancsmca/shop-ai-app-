package com.shop.notification.api;

import com.shop.notification.application.FailedMessageService;
import com.shop.notification.application.ListOptions;
import com.shop.notification.application.ManyMessagesResult;
import com.shop.notification.application.ManyMessagesService;
import com.shop.notification.domain.FailedMessageStatus;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** For the admin page "Failed messages". SecurityConfig checks the role. */
@RestController
@RequestMapping("/api/admin/failed-messages")
public class AdminFailedMessageController {

    private final FailedMessageService failedMessageService;
    private final ManyMessagesService manyMessagesService;

    public AdminFailedMessageController(FailedMessageService failedMessageService, ManyMessagesService manyMessagesService) {
        this.failedMessageService = failedMessageService;
        this.manyMessagesService = manyMessagesService;
    }

    /** q: words of the message, or an order number. */
    @GetMapping
    public FailedMessagePageResponse list(@RequestParam(defaultValue = "") @Size(max = 200) String q,
                                          @RequestParam(required = false) FailedMessageStatus status,
                                          @ParameterObject ListOptions options,
                                          @RequestParam(defaultValue = "0") @Min(0) int page,
                                          @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return FailedMessagePageResponse.from(failedMessageService.list(q, status, options, page, size));
    }

    /** Sends all open messages of this search again, the oldest first. Not more than 100 with one call. */
    @PostMapping("/retry")
    public ManyMessagesResult retryAll(@AuthenticationPrincipal Jwt login,
                                       @RequestParam(defaultValue = "") @Size(max = 200) String q) {
        return manyMessagesService.retryAll(q, login.getSubject());
    }

    /** Ignores all open messages of this search. expected: how many the admin saw. If there are more or less now, it is a 409. */
    @PostMapping("/ignore")
    public ManyMessagesResult ignoreAll(@AuthenticationPrincipal Jwt login,
                                        @RequestParam(defaultValue = "") @Size(max = 200) String q,
                                        @RequestParam @Min(0) long expected) {
        return manyMessagesService.ignoreAll(q, expected, login.getSubject());
    }

    @PostMapping("/{id}/retry")
    public FailedMessageResponse retry(@AuthenticationPrincipal Jwt login, @PathVariable Long id) {
        return FailedMessageResponse.from(failedMessageService.retry(id, login.getSubject()));
    }

    @PostMapping("/{id}/ignore")
    public FailedMessageResponse ignore(@AuthenticationPrincipal Jwt login, @PathVariable Long id) {
        return FailedMessageResponse.from(failedMessageService.ignore(id, login.getSubject()));
    }
}
