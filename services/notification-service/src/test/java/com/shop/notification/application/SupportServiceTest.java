package com.shop.notification.application;

import com.shop.notification.domain.BusinessRuleException;
import com.shop.notification.domain.Email;
import com.shop.notification.domain.SupportRequest;
import com.shop.notification.domain.SupportStatus;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SupportServiceTest {

    private final SupportRequestRepository requests = mock(SupportRequestRepository.class);
    private final NotificationRepository notifications = mock(NotificationRepository.class);
    private final EmailRepository emails = mock(EmailRepository.class);
    private final SupportService service = new SupportService(requests, notifications, emails, Duration.ofDays(180));

    @Test
    void theAnswerGoesToTheCustomerAsMessageAndEmail() {
        SupportRequest request = new SupportRequest("customer-1", "Do you deliver on Sunday?", null);
        when(requests.findById(7L)).thenReturn(Optional.of(request));

        service.answer(7L, " Yes, we do. ");

        assertEquals(SupportStatus.ANSWERED, request.getStatus());
        ArgumentCaptor<Email> email = ArgumentCaptor.forClass(Email.class);
        verify(emails).save(email.capture());
        verify(notifications).save(any());
        assertEquals("customer-1", email.getValue().getCustomerId());
        assertEquals("Yes, we do.", email.getValue().getText());
    }

    @Test
    void aSecondAnswerIsRefusedAndSendsNoEmail() {
        SupportRequest request = new SupportRequest("customer-1", "Do you deliver on Sunday?", null);
        request.answer("Yes, we do.");
        when(requests.findById(7L)).thenReturn(Optional.of(request));

        BusinessRuleException exception =
                assertThrows(BusinessRuleException.class, () -> service.answer(7L, "No, we do not."));

        assertEquals("ALREADY_ANSWERED", exception.getCode());
        assertEquals("Yes, we do.", request.getAnswer());
        verify(emails, never()).save(any());
    }

    @Test
    void answeredQuestionsAreDeletedAfterHalfAYear() {
        service.deleteOld();

        ArgumentCaptor<Instant> time = ArgumentCaptor.forClass(Instant.class);
        verify(requests).deleteAnsweredBefore(time.capture());
        assertEquals(180, Duration.between(time.getValue(), Instant.now()).toDays());
    }

    @Test
    void aCustomerCanHaveOnlyFiveOpenQuestions() {
        when(requests.countByCustomerIdAndStatus("customer-1", SupportStatus.OPEN)).thenReturn(5L);

        BusinessRuleException exception =
                assertThrows(BusinessRuleException.class, () -> service.create("customer-1", "One more", null));

        assertEquals("TOO_MANY_OPEN_QUESTIONS", exception.getCode());
        verify(requests, never()).save(any());
    }
}
