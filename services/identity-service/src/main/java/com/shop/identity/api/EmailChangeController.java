package com.shop.identity.api;

import com.shop.identity.application.EmailChangeService;
import com.shop.identity.domain.User;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Both need the login of a customer, see SecurityConfig. */
@RestController
@RequestMapping("/api/auth")
public class EmailChangeController {

    private final EmailChangeService emailChangeService;

    public EmailChangeController(EmailChangeService emailChangeService) {
        this.emailChangeService = emailChangeService;
    }

    /** Sends a link to the new address. The old address stays until the customer uses the link. */
    @PostMapping("/change-email")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void changeEmail(@AuthenticationPrincipal Jwt login, @Valid @RequestBody ChangeEmailRequest request) {
        emailChangeService.sendLink(login.getSubject(), request.password(), request.newEmail());
    }

    @PostMapping("/confirm-email")
    public AccountResponse confirmEmail(@AuthenticationPrincipal Jwt login,
                                        @Valid @RequestBody ConfirmEmailRequest request) {
        User customer = emailChangeService.confirm(login.getSubject(), request.token());
        return new AccountResponse(customer.getEmail(), customer.getFullName());
    }
}
