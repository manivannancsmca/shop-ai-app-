package com.shop.notification.api;

import com.shop.notification.application.EmailSender;
import com.shop.notification.application.UserInfo;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * For identity-service only, not for browsers.
 * A link is a secret: with it, anyone could change the password. So we send it directly,
 * and never write it to Kafka, the database or the log. The same for the address of a deleted account.
 */
@RestController
public class InternalEmailController {

    private final EmailSender emailSender;

    public InternalEmailController(EmailSender emailSender) {
        this.emailSender = emailSender;
    }

    @PostMapping("/internal/password-reset-emails")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void sendPasswordReset(@Valid @RequestBody LinkEmailRequest request) {
        emailSender.send(new UserInfo(request.email(), request.fullName()), "Choose a new password",
                "Open this link to choose a new password. It works for 30 minutes.\n\n" + request.link()
                        + "\n\nIf you did not ask for this, you can ignore this email.");
    }

    @PostMapping("/internal/account-deleted-emails")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void sendAccountDeleted(@Valid @RequestBody AccountDeletedEmailRequest request) {
        emailSender.send(new UserInfo(request.email(), request.fullName()), "Your account is deleted",
                "Your Kadai account is deleted, as you asked. This is our last email to you.\n\n"
                        + "We keep your old orders for the bookkeeping, but without your name and address.");
    }

    @PostMapping("/internal/email-change-emails")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void sendEmailChange(@Valid @RequestBody LinkEmailRequest request) {
        emailSender.send(new UserInfo(request.email(), request.fullName()), "Confirm your new email address",
                "Open this link to use this address for your Kadai account. It works for 30 minutes.\n\n" + request.link()
                        + "\n\nIf you did not ask for this, you can ignore this email.");
    }
}
