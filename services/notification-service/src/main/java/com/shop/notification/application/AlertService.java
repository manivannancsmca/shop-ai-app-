package com.shop.notification.application;

import com.shop.notification.domain.Alert;
import com.shop.notification.domain.AlertKind;
import com.shop.notification.domain.Email;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;

/**
 * Remembers which problems are there now. So the admins get one email when a problem starts,
 * and not a new one every minute.
 */
@Service
public class AlertService {

    private final AlertRepository alertRepository;
    private final EmailRepository emailRepository;
    private final UserClient userClient;
    private final Duration remindAfter;
    private final String websiteUrl;

    public AlertService(AlertRepository alertRepository, EmailRepository emailRepository, UserClient userClient,
                        @Value("${alert.remind-after}") Duration remindAfter,
                        @Value("${alert.website-url}") String websiteUrl) {
        this.alertRepository = alertRepository;
        this.emailRepository = emailRepository;
        this.userClient = userClient;
        this.remindAfter = remindAfter;
        this.websiteUrl = websiteUrl;
    }

    /** The problem is there. If identity-service does not answer, we save nothing and try again at the next check. */
    @Transactional
    public void report(AlertKind kind, String text) {
        Alert alert = alertRepository.findByKindAndEndedAtIsNull(kind).orElse(null);
        if (alert == null) {
            alert = alertRepository.save(new Alert(kind, text));
            sendToAdmins(kind.getTitle(), alert);
            return;
        }
        alert.changeText(text);
        if (alert.needsReminder(remindAfter)) {
            sendToAdmins("Reminder: " + kind.getTitle(), alert);
            alert.markSent();
        }
    }

    /** The problem is not there, or not any more. */
    @Transactional
    public void end(AlertKind kind) {
        alertRepository.findByKindAndEndedAtIsNull(kind).ifPresent(Alert::end);
    }

    /**
     * A customer paid for an order that was already cancelled. This comes from an event and not from AlertJob,
     * because the refund needs only some seconds: a check every minute would not see it.
     */
    @Transactional
    public void paidTooLate(Long orderId) {
        if (alertRepository.existsByKindAndOrderId(AlertKind.PAID_TOO_LATE, orderId)) {
            return; // Kafka can deliver an event twice, but the admins get only one email
        }
        Alert alert = alertRepository.save(new Alert(AlertKind.PAID_TOO_LATE, orderId, "The customer paid for order KD-"
                + orderId + " after it was cancelled. The money goes back automatically. "
                + "If this alert is still there after some minutes, please look at the log of payment-service."));
        sendToAdmins(AlertKind.PAID_TOO_LATE.getTitle(), alert);
    }

    /** The money is back. Most refunds have no alert, then nothing happens. */
    @Transactional
    public void refunded(Long orderId) {
        alertRepository.findByKindAndOrderId(AlertKind.PAID_TOO_LATE, orderId).ifPresent(Alert::end);
    }

    /** EmailJob sends the emails a few seconds later. */
    private void sendToAdmins(String subject, Alert alert) {
        for (String adminId : userClient.getAdminIds()) {
            emailRepository.save(new Email(adminId, subject, alert.getText() + "\n\n" + websiteUrl + alert.getPage()));
        }
    }

    /** onlyOpen: only the problems that are still there. */
    @Transactional(readOnly = true)
    public Page<Alert> list(String text, boolean onlyOpen, ListOptions options, int page, int size) {
        Sort sort = options.toSort(Sort.by("id").descending(), "id", "kind", "startedAt");
        return alertRepository.findAll(AdminFilter.alerts(text, onlyOpen).and(options.onTheseDays("startedAt")),
                PageRequest.of(page, size, sort));
    }
}
