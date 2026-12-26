package com.shop.notification.application;

import com.shop.notification.domain.Email;
import com.shop.notification.domain.SupportRequest;
import com.shop.notification.domain.SupportStatus;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class MorningEmailJobTest {

    private final SupportRequestRepository questions = mock(SupportRequestRepository.class);
    private final EmailRepository emails = mock(EmailRepository.class);
    private final UserClient users = mock(UserClient.class);
    private final MorningEmailJob job = new MorningEmailJob(questions, emails, users, "http://shop");

    @Test
    void everyAdminGetsOneEmail() {
        SupportRequest oldest = mock(SupportRequest.class);
        when(oldest.getCreatedAt()).thenReturn(Instant.parse("2026-12-26T20:00:00Z")); // already the 27th in India
        when(questions.findFirstByStatusOrderByCreatedAt(SupportStatus.OPEN)).thenReturn(Optional.of(oldest));
        when(questions.countByStatus(SupportStatus.OPEN)).thenReturn(3L);
        when(users.getAdminIds()).thenReturn(List.of("admin-1", "admin-2"));

        job.tellAdmins();

        ArgumentCaptor<Email> email = ArgumentCaptor.forClass(Email.class);
        verify(emails, times(2)).save(email.capture());
        assertEquals("admin-2", email.getValue().getCustomerId());
        assertEquals("Questions of customers without an answer: 3. The oldest one is from 27 December, 01:30.\n\n"
                + "http://shop/admin/support?status=OPEN", email.getValue().getText());
    }

    @Test
    void withoutAnOpenQuestionThereIsNoEmail() {
        when(questions.findFirstByStatusOrderByCreatedAt(SupportStatus.OPEN)).thenReturn(Optional.empty());

        job.tellAdmins();

        verifyNoInteractions(emails, users);
    }
}
