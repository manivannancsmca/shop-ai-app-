package com.shop.notification.application;

import com.shop.notification.domain.AlertKind;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Duration;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AlertJobTest {

    private final StatusClient status = mock(StatusClient.class);
    private final SupportRequestRepository requests = mock(SupportRequestRepository.class);
    private final AlertService alerts = mock(AlertService.class);
    private final AlertJob job = new AlertJob(status, requests, alerts, Duration.ofHours(4));

    @Test
    void withoutProblemsNothingIsReported() {
        job.checkAll();

        verify(alerts, never()).report(any(), any());
        for (AlertKind kind : AlertKind.values()) {
            verify(alerts).end(kind);
        }
    }

    @ParameterizedTest
    @CsvSource({"50, AI_MONEY_50", "79, AI_MONEY_50", "80, AI_MONEY_80", "99, AI_MONEY_80", "100, AI_MONEY_100", "250, AI_MONEY_100"})
    void onlyTheHighestLevelIsReported(int percent, AlertKind expected) {
        when(status.getUsedAiPercent()).thenReturn(percent);

        job.checkAll();

        for (AlertKind kind : new AlertKind[]{AlertKind.AI_MONEY_50, AlertKind.AI_MONEY_80, AlertKind.AI_MONEY_100}) {
            if (kind == expected) {
                verify(alerts).report(eq(kind), any());
            } else {
                verify(alerts).end(kind);
            }
        }
    }

    @Test
    void aServiceThatIsDownDoesNotStopTheOtherChecks() {
        when(status.countStuckOrders()).thenThrow(new IllegalStateException("order-service is down"));
        when(requests.countByStatusAndCreatedAtBefore(any(), any())).thenReturn(2L);

        job.checkAll();

        verify(alerts).report(eq(AlertKind.WAITING_QUESTIONS), any());
        verify(alerts, never()).report(eq(AlertKind.STUCK_ORDERS), any());
        verify(alerts, never()).end(AlertKind.STUCK_ORDERS); // we do not know if the problem is gone
    }
}
