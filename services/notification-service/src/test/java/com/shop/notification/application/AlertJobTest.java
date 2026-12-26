package com.shop.notification.application;

import com.shop.notification.domain.AlertKind;
import com.shop.notification.domain.FailedMessageStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Duration;
import java.util.EnumSet;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AlertJobTest {

    private final StatusClient status = mock(StatusClient.class);
    private final SupportRequestRepository requests = mock(SupportRequestRepository.class);
    private final FailedMessageRepository failedMessages = mock(FailedMessageRepository.class);
    private final AlertService alerts = mock(AlertService.class);
    private final ApplicationCheck applicationCheck = mock(ApplicationCheck.class);
    private final WaitingMessagesCheck waitingMessagesCheck = mock(WaitingMessagesCheck.class);
    private final BackupCheck backupCheck = mock(BackupCheck.class);
    private final AlertJob job = new AlertJob(status, requests, failedMessages, alerts,
            applicationCheck, waitingMessagesCheck, backupCheck, Duration.ofHours(4), 2);

    @BeforeEach
    void allIsGood() {
        when(status.getWeakAiAreas()).thenReturn("");
        when(status.countCheckouts()).thenReturn(new Checkouts(0, 0));
    }

    @Test
    void withoutProblemsNothingIsReported() {
        job.checkAll();

        verify(alerts, never()).report(any(), any());
        verify(applicationCheck).run();
        verify(waitingMessagesCheck).run();
        verify(backupCheck).run();
        // These three classes end their alerts themselves, and PAID_TOO_LATE ends with an event
        EnumSet<AlertKind> others = EnumSet.of(AlertKind.APPLICATION_DOWN, AlertKind.AI_APPLICATION_DOWN,
                AlertKind.WAITING_MESSAGES, AlertKind.BACKUP_TOO_OLD, AlertKind.PAID_TOO_LATE);
        for (AlertKind kind : EnumSet.complementOf(others)) {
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
    void failedMessagesAreReported() {
        when(failedMessages.countByStatus(FailedMessageStatus.OPEN)).thenReturn(1L);

        job.checkAll();

        verify(alerts).report(eq(AlertKind.FAILED_MESSAGES), any());
    }

    @Test
    void worseAnswersAreReported() {
        when(status.getWeakAiAreas()).thenReturn("SAFETY");

        job.checkAll();

        verify(alerts).report(eq(AlertKind.AI_QUALITY), any());
    }

    @ParameterizedTest
    @CsvSource({"100, 2, false", "149, 3, true", "150, 3, false", "3, 3, true", "2, 2, false"})
    void manyFailedCheckoutsAreReported(int total, int failed, boolean isProblem) {
        when(status.countCheckouts()).thenReturn(new Checkouts(total, failed));

        job.checkAll();

        if (isProblem) {
            verify(alerts).report(eq(AlertKind.CHECKOUT_ERRORS), any());
        } else {
            verify(alerts).end(AlertKind.CHECKOUT_ERRORS);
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
