package com.shop.identity.application;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

/** The last email to a customer: the account is deleted. */
@Service
public class AccountDeletedEmailService {

    private static final Logger log = LoggerFactory.getLogger(AccountDeletedEmailService.class);

    private final NotificationClient notificationClient;

    public AccountDeletedEmailService(NotificationClient notificationClient) {
        this.notificationClient = notificationClient;
    }

    /**
     * Call this after the account is deleted, not before. The customer does not wait for it (@Async).
     * We try only once: to try again later, we would have to keep the email address, and we just promised to delete it.
     */
    @Async
    public void send(String email, String fullName) {
        try {
            notificationClient.sendAccountDeletedEmail(email, fullName);
        } catch (RuntimeException exception) {
            log.warn("The email about a deleted account was not sent", exception);
        }
    }
}
