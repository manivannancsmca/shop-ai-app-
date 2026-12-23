package com.shop.notification.application;

import com.shop.notification.domain.Email;
import com.shop.notification.domain.EmailStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mail.MailSendException;

import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class EmailJobTest {

    private final EmailRepository emails = mock(EmailRepository.class);
    private final UserClient users = mock(UserClient.class);
    private final EmailSender sender = mock(EmailSender.class);
    private final EmailJob job = new EmailJob(emails, users, sender, List.of(Duration.ofMinutes(1)));

    private final UserInfo ann = new UserInfo("ann@example.com", "Ann");
    private final Email email = new Email("customer-1", "Subject", "Text");

    @BeforeEach
    void setUp() {
        when(emails.findTop20ByStatusAndNextTryAtBeforeOrderById(any(), any())).thenReturn(List.of(email));
        when(users.getUser("customer-1")).thenReturn(ann);
    }

    @Test
    void sendsAWaitingEmail() {
        job.sendWaitingEmails();

        verify(sender).send(ann, "Subject", "Text");
        assertEquals(EmailStatus.SENT, email.getStatus());
    }

    @Test
    void triesAgainAndThenGivesUp() {
        doThrow(new MailSendException("no mail server")).when(sender).send(any(), any(), any());

        job.sendWaitingEmails();
        assertEquals(EmailStatus.WAITING, email.getStatus());

        job.sendWaitingEmails(); // there was only one retry delay
        assertEquals(EmailStatus.FAILED, email.getStatus());
    }
}
