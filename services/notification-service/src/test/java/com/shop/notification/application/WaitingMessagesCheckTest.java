package com.shop.notification.application;

import com.shop.notification.domain.AlertKind;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class WaitingMessagesCheckTest {

    private final WaitingMessagesClient kafka = mock(WaitingMessagesClient.class);
    private final AlertService alerts = mock(AlertService.class);

    private void run(WaitingMessagesCheck check, long handled, long end) {
        when(kafka.readAll()).thenReturn(List.of(new WaitingMessages("cart-service", "order.events.v1-0", handled, end)));
        check.run();
    }

    @Test
    void nothingWaits() {
        run(new WaitingMessagesCheck(kafka, alerts, Duration.ZERO), 5, 5);

        verify(alerts).end(AlertKind.WAITING_MESSAGES);
        verify(alerts, never()).report(any(), any());
    }

    @Test
    void aMessageWaitsTooLong() {
        WaitingMessagesCheck check = new WaitingMessagesCheck(kafka, alerts, Duration.ZERO);
        run(check, 5, 6);
        run(check, 5, 6);

        verify(alerts).report(eq(AlertKind.WAITING_MESSAGES), contains("cart-service"));
    }

    @Test
    void newMessagesWaitButTheOldOnesAreHandled() {
        WaitingMessagesCheck check = new WaitingMessagesCheck(kafka, alerts, Duration.ZERO);
        run(check, 5, 8);
        run(check, 8, 11);
        run(check, 11, 14);

        verify(alerts, never()).report(any(), any());
    }

    @Test
    void theServiceWorksButItIsTooSlow() {
        WaitingMessagesCheck check = new WaitingMessagesCheck(kafka, alerts, Duration.ZERO);
        run(check, 5, 100);
        run(check, 20, 200);

        verify(alerts).report(eq(AlertKind.WAITING_MESSAGES), any());
    }

    @Test
    void lessThanTheLimitIsNoProblem() {
        WaitingMessagesCheck check = new WaitingMessagesCheck(kafka, alerts, Duration.ofMinutes(10));
        run(check, 5, 6);
        run(check, 5, 6);

        verify(alerts, never()).report(any(), any());
        verify(alerts, never()).end(any()); // an alert from before stays open
    }
}
