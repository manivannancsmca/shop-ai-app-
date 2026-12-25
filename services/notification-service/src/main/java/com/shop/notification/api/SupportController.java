package com.shop.notification.api;

import com.shop.notification.application.SupportService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** The questions of the customer who is logged in. */
@RestController
@RequestMapping("/api/support-requests")
public class SupportController {

    private final SupportService supportService;

    public SupportController(SupportService supportService) {
        this.supportService = supportService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SupportRequestResponse create(@AuthenticationPrincipal Jwt login,
                                         @Valid @RequestBody NewSupportRequest request) {
        return SupportRequestResponse.from(
                supportService.create(login.getSubject(), request.text(), request.kadaiAnswer()));
    }

    @GetMapping
    public SupportRequestPageResponse list(@AuthenticationPrincipal Jwt login,
                                           @RequestParam(defaultValue = "0") @Min(0) int page,
                                           @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return SupportRequestPageResponse.from(supportService.listOwn(login.getSubject(), page, size));
    }
}
