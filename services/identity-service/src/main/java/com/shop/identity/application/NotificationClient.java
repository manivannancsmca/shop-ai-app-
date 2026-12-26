package com.shop.identity.application;

/** Asks notification-service to send an email. */
public interface NotificationClient {

    void sendPasswordResetEmail(String email, String fullName, String link);

    void sendEmailChangeEmail(String newEmail, String fullName, String link);

    void sendAccountDeletedEmail(String email, String fullName);
}
