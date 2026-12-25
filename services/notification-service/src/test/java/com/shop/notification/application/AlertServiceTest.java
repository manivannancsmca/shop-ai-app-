package com.shop.notification.application;

import com.shop.notification.domain.Alert;
import com.shop.notification.domain.AlertKind;
import com.shop.notification.domain.Email;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AlertServiceTest {

    private final AlertRepository alerts = mock(AlertRepository.class);
    private final EmailRepository emails = mock(EmailRepository.class);
    private final UserClient users = mock(UserClient.class);

    private final Alert openAlert = new Alert(AlertKind.STUCK_ORDERS, "Stuck: 1");

    @BeforeEach
    void setUp() {
        when(users.getAdminIds()).thenReturn(List.of("admin-1", "admin-2"));
        when(alerts.findByKindAndEndedAtIsNull(any())).thenReturn(Optional.empty());
    }

    @Test
    void aNewProblemSendsAnEmailToEveryAdmin() {
        service(Duration.ofHours(24)).report(AlertKind.STUCK_ORDERS, "Stuck: 1");

        ArgumentCaptor<Email> email = ArgumentCaptor.forClass(Email.class);
        verify(emails, times(2)).save(email.capture());
        verify(alerts).save(any());
        assertEquals("admin-2", email.getValue().getCustomerId());
        assertEquals("Orders are stuck", email.getValue().getSubject());
        assertEquals("Stuck: 1\n\nhttp://shop/admin/orders?stuck=true", email.getValue().getText());
    }

    @Test
    void theSameProblemSendsNoSecondEmail() {
        when(alerts.findByKindAndEndedAtIsNull(AlertKind.STUCK_ORDERS)).thenReturn(Optional.of(openAlert));

        service(Duration.ofHours(24)).report(AlertKind.STUCK_ORDERS, "Stuck: 2");

        assertEquals("Stuck: 2", openAlert.getText());
        verify(emails, never()).save(any());
        verify(alerts, never()).save(any());
    }

    @Test
    void aLongProblemSendsAReminder() throws InterruptedException {
        when(alerts.findByKindAndEndedAtIsNull(AlertKind.STUCK_ORDERS)).thenReturn(Optional.of(openAlert));
        Thread.sleep(5); // the alert is now older than 1 millisecond

        service(Duration.ofMillis(1)).report(AlertKind.STUCK_ORDERS, "Stuck: 2");

        ArgumentCaptor<Email> email = ArgumentCaptor.forClass(Email.class);
        verify(emails, times(2)).save(email.capture());
        assertEquals("Reminder: Orders are stuck", email.getValue().getSubject());
    }

    @Test
    void aSolvedProblemIsClosed() {
        when(alerts.findByKindAndEndedAtIsNull(AlertKind.STUCK_ORDERS)).thenReturn(Optional.of(openAlert));

        service(Duration.ofHours(24)).end(AlertKind.STUCK_ORDERS);

        assertNotNull(openAlert.getEndedAt());
    }

    private AlertService service(Duration remindAfter) {
        return new AlertService(alerts, emails, users, remindAfter, "http://shop");
    }
}
