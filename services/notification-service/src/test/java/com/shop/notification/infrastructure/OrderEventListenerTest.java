package com.shop.notification.infrastructure;

import com.shop.events.OrderEvent;
import com.shop.notification.application.NotificationService;
import com.shop.notification.application.OrderChanged;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OrderEventListenerTest {

    private static final byte[] MESSAGE = {1, 2, 3};

    private final AvroEventReader reader = mock(AvroEventReader.class);
    private final NotificationService notifications = mock(NotificationService.class);
    private final ApplicationEventPublisher publisher = mock(ApplicationEventPublisher.class);
    private final OrderEventListener listener = new OrderEventListener(reader, notifications, publisher);
    private final OrderEvent event = new OrderEvent();

    OrderEventListenerTest() {
        event.setOrderId(10001L);
        when(reader.read("order.events.v1", MESSAGE)).thenReturn(event);
    }

    @Test
    void theCustomerAndTheAdminsHearAboutTheOrder() {
        listener.onOrderEvent(MESSAGE);

        verify(notifications).orderChanged(event);
        verify(publisher).publishEvent(new OrderChanged(10001L));
    }

    @Test
    void ifTheMessageCannotBeSavedKafkaTriesAgainAndTheAdminsHearItThen() {
        doThrow(new IllegalStateException("The database is down.")).when(notifications).orderChanged(event);

        assertThrows(IllegalStateException.class, () -> listener.onOrderEvent(MESSAGE));

        verify(publisher, never()).publishEvent(any());
    }
}
