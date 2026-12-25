package com.shop.notification.application;

import com.shop.notification.domain.AlertKind;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import java.time.Duration;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ApplicationCheckTest {

    private final StatusClient status = mock(StatusClient.class);
    private final AlertService alerts = mock(AlertService.class);
    private final ApplicationList list =
            new ApplicationList(Map.of("cart", "cart-url", "order", "order-url"), Map.of("rag", "rag-url"));

    private ApplicationCheck check(Duration downLimit) {
        when(status.isRunning(anyString())).thenReturn(true);
        return new ApplicationCheck(status, alerts, list, downLimit);
    }

    @Test
    void allAreRunning() {
        check(Duration.ZERO).run();

        verify(alerts, never()).report(any(), any());
        verify(alerts).end(AlertKind.APPLICATION_DOWN);
        verify(alerts).end(AlertKind.AI_APPLICATION_DOWN);
    }

    @Test
    void aRestartIsNoProblem() {
        ApplicationCheck check = check(Duration.ofMinutes(3));
        when(status.isRunning("cart-url")).thenReturn(false);

        check.run();
        check.run();

        verify(alerts, never()).report(any(), any());
        verify(alerts, never()).end(AlertKind.APPLICATION_DOWN); // an alert from before stays open
    }

    @Test
    void theAiApplicationsHaveTheirOwnAlert() {
        ApplicationCheck check = check(Duration.ZERO);
        when(status.isRunning("rag-url")).thenReturn(false);

        check.run();

        verify(alerts).report(eq(AlertKind.AI_APPLICATION_DOWN), contains("rag"));
        verify(alerts).end(AlertKind.APPLICATION_DOWN);
    }

    @Test
    void aSecondApplicationStartsANewAlert() {
        ApplicationCheck check = check(Duration.ZERO);
        when(status.isRunning("cart-url")).thenReturn(false);
        check.run();
        check.run();
        when(status.isRunning("order-url")).thenReturn(false);
        check.run();

        InOrder order = inOrder(alerts);
        order.verify(alerts).end(AlertKind.APPLICATION_DOWN);
        order.verify(alerts, times(2)).report(eq(AlertKind.APPLICATION_DOWN), contains("Not running: cart."));
        order.verify(alerts).end(AlertKind.APPLICATION_DOWN);
        order.verify(alerts).report(eq(AlertKind.APPLICATION_DOWN), contains("Not running: cart, order."));
    }
}
