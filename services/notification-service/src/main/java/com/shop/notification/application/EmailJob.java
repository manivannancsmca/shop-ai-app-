package com.shop.notification.application;

import com.shop.notification.domain.Email;
import com.shop.notification.domain.EmailStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

/**
 * Sends the emails that are waiting.
 * If the application stops after sending and before saving, the email is sent a second time.
 * This is rare, and better than an email that never arrives.
 */
@Component
public class EmailJob {

    private static final Logger log = LoggerFactory.getLogger(EmailJob.class);

    private final EmailRepository emailRepository;
    private final UserClient userClient;
    private final EmailSender emailSender;
    private final List<Duration> retryDelays;

    public EmailJob(EmailRepository emailRepository, UserClient userClient, EmailSender emailSender,
                    @Value("${notification.retry-delays}") List<Duration> retryDelays) {
        this.emailRepository = emailRepository;
        this.userClient = userClient;
        this.emailSender = emailSender;
        this.retryDelays = retryDelays;
    }

    @Scheduled(fixedDelayString = "3s")
    public void sendWaitingEmails() {
        List<Email> emails = emailRepository.findTop20ByStatusAndNextTryAtBeforeOrderById(
                EmailStatus.WAITING, Instant.now());
        for (Email email : emails) {
            send(email);
        }
    }

    private void send(Email email) {
        try {
            UserInfo user = userClient.getUser(email.getCustomerId());
            emailSender.send(user, email.getSubject(), email.getText());
            email.markSent();
        } catch (RuntimeException exception) {
            email.tryFailed(retryDelays);
            if (email.getStatus() == EmailStatus.FAILED) {
                log.error("ALERT: email {} was not sent. We gave up", email.getId(), exception);
            } else {
                log.warn("Email {} was not sent. Next try at {}. Problem: {}",
                        email.getId(), email.getNextTryAt(), exception.getMessage());
            }
        }
        emailRepository.save(email);
    }
}
