package com.shop.notification.application;

import com.shop.notification.domain.BusinessRuleException;
import com.shop.notification.domain.FailedMessage;
import com.shop.notification.domain.FailedMessageStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ManyMessagesServiceTest {

    private final FailedMessageService failedMessages = mock(FailedMessageService.class);
    private final ManyMessagesService service = new ManyMessagesService(failedMessages);

    /** The search finds 250 messages, and three of them are on the first page. */
    @BeforeEach
    void setUp() {
        List<FailedMessage> firstPage = List.of(message(1L), message(2L), message(3L));
        when(failedMessages.listOldestFirst("inventory", FailedMessageStatus.OPEN, ManyMessagesService.LIMIT))
                .thenReturn(new PageImpl<>(firstPage, PageRequest.of(0, 3), 250));
    }

    @Test
    void sendsTheOldestFirstAndSaysHowManyAreLeft() {
        assertEquals(new ManyMessagesResult(3, 247), service.retryAll("inventory", "admin-1"));

        InOrder order = inOrder(failedMessages);
        order.verify(failedMessages).retry(1L, "admin-1");
        order.verify(failedMessages).retry(2L, "admin-1");
        order.verify(failedMessages).retry(3L, "admin-1");
    }

    @Test
    void skipsAMessageOfAnotherAdmin() {
        when(failedMessages.retry(2L, "admin-1")).thenThrow(new BusinessRuleException("ALREADY_DONE", "Too late"));

        assertEquals(new ManyMessagesResult(2, 247), service.retryAll("inventory", "admin-1"));
        verify(failedMessages).retry(3L, "admin-1");
    }

    @Test
    void stopsIfKafkaDoesNotAnswer() {
        when(failedMessages.retry(2L, "admin-1")).thenThrow(new IllegalStateException("Kafka did not take the message"));

        assertThrows(IllegalStateException.class, () -> service.retryAll("inventory", "admin-1"));
        verify(failedMessages, never()).retry(3L, "admin-1");
    }

    @Test
    void ignoresAllThatTheAdminSaw() {
        assertEquals(new ManyMessagesResult(3, 247), service.ignoreAll("inventory", 250, "admin-1"));

        verify(failedMessages).ignore(1L, "admin-1");
        verify(failedMessages).ignore(3L, "admin-1");
        verify(failedMessages, never()).retry(any(), any());
    }

    @Test
    void ignoresNothingIfANewMessageCame() {
        BusinessRuleException problem = assertThrows(BusinessRuleException.class,
                () -> service.ignoreAll("inventory", 249, "admin-1"));

        assertEquals("LIST_CHANGED", problem.getCode());
        verify(failedMessages, never()).ignore(any(), any());
    }

    private FailedMessage message(Long id) {
        FailedMessage message = mock(FailedMessage.class);
        when(message.getId()).thenReturn(id);
        return message;
    }
}
