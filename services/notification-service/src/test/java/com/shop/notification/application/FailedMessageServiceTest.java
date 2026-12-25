package com.shop.notification.application;

import com.shop.notification.domain.BusinessRuleException;
import com.shop.notification.domain.FailedMessage;
import com.shop.notification.domain.FailedMessageStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class FailedMessageServiceTest {

    private final FailedMessageRepository messages = mock(FailedMessageRepository.class);
    private final MessageSender sender = mock(MessageSender.class);
    private final FailedMessageService service = new FailedMessageService(messages, sender);

    private final byte[] payload = {0, 1, 2};
    private final FailedMessage message = new FailedMessage("order.events.v1-dlt", 0, 5, "order.events.v1", "10001",
            payload, "OrderPlaced", "inventory-service", "MySQL was down", Instant.now());

    @BeforeEach
    void setUp() {
        when(messages.findById(1L)).thenReturn(Optional.of(message));
    }

    @Test
    void sendsTheSameMessageToItsOldTopic() {
        service.retry(1L, "admin-1");

        verify(sender).send("order.events.v1", "10001", payload);
        assertEquals(FailedMessageStatus.RETRIED, message.getStatus());
    }

    @Test
    void aMessageIsSentOnlyOnce() {
        service.retry(1L, "admin-1");

        assertThrows(BusinessRuleException.class, () -> service.retry(1L, "admin-2"));
        assertThrows(BusinessRuleException.class, () -> service.ignore(1L, "admin-2"));
        verify(sender).send(any(), any(), any());
    }

    @Test
    void anIgnoredMessageIsNotSent() {
        service.ignore(1L, "admin-1");

        assertEquals(FailedMessageStatus.IGNORED, message.getStatus());
        verify(sender, never()).send(any(), any(), any());
    }
}
