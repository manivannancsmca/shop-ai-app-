package com.shop.notification.application;

import com.shop.notification.domain.BusinessRuleException;
import com.shop.notification.domain.Email;
import com.shop.notification.domain.SupportRequest;
import com.shop.notification.domain.SupportStatus;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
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
    private final ApplicationEventPublisher publisher = mock(ApplicationEventPublisher.class);
    private final SupportService service =
            new SupportService(requests, notifications, emails, publisher, Duration.ofDays(180));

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
        when(requests.findConversationsAnsweredBefore(any())).thenReturn(List.of(7L));

        service.deleteOld();

        ArgumentCaptor<Instant> time = ArgumentCaptor.forClass(Instant.class);
        verify(requests).findConversationsAnsweredBefore(time.capture());
        verify(requests).deleteConversations(List.of(7L));
        assertEquals(180, Duration.between(time.getValue(), Instant.now()).toDays());
    }

    @Test
    void aCustomerCanWriteBackAfterOurAnswer() {
        SupportRequest first = firstQuestion();
        first.answer("Yes, we do.");
        when(requests.findConversation(7L)).thenReturn(List.of(first));
        when(requests.save(any())).thenAnswer(call -> call.getArgument(0));

        SupportRequest followUp = service.followUp("customer-1", 7L, " Also in Pune? ");

        assertEquals("Also in Pune?", followUp.getText());
        assertEquals(SupportStatus.OPEN, followUp.getStatus());
        assertEquals("customer-1", followUp.getCustomerId());
        assertEquals("S-7", followUp.getFirstNumber());
    }

    @Test
    void theEmailAboutAFollowUpHasTheNumberOfTheFirstQuestion() {
        SupportRequest followUp = SupportRequest.followUp(firstQuestion(), "Also in Pune?");
        when(requests.findById(9L)).thenReturn(Optional.of(followUp));

        service.answer(9L, "Yes.");

        ArgumentCaptor<Email> email = ArgumentCaptor.forClass(Email.class);
        verify(emails).save(email.capture());
        assertEquals("We answered your question S-7", email.getValue().getSubject());
    }

    @Test
    void aCustomerWaitsForOurAnswerBeforeWritingBack() {
        SupportRequest first = firstQuestion();
        when(requests.findConversation(7L)).thenReturn(List.of(first));

        BusinessRuleException exception =
                assertThrows(BusinessRuleException.class, () -> service.followUp("customer-1", 7L, "Hello?"));

        assertEquals("WAIT_FOR_ANSWER", exception.getCode());
        verify(requests, never()).save(any());
    }

    @Test
    void nobodyCanWriteIntoTheQuestionOfAnotherCustomer() {
        firstQuestion();

        assertThrows(NotFoundException.class, () -> service.followUp("customer-2", 7L, "Hello?"));
        verify(requests, never()).save(any());
    }

    /** The question 7 of customer-1. The database gives the id, so the test must write it. */
    private SupportRequest firstQuestion() {
        SupportRequest first = new SupportRequest("customer-1", "Do you deliver on Sunday?", null);
        ReflectionTestUtils.setField(first, "id", 7L);
        when(requests.findByIdAndCustomerIdAndFirstIdIsNull(7L, "customer-1")).thenReturn(Optional.of(first));
        return first;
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
