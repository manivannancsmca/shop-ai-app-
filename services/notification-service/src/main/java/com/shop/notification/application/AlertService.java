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
            alertRepository.save(new Alert(kind, text));
            sendToAdmins(kind.getTitle(), kind, text);
            return;
        }
        alert.changeText(text);
        if (alert.needsReminder(remindAfter)) {
            sendToAdmins("Reminder: " + kind.getTitle(), kind, text);
            alert.markSent();
        }
    }

    /** The problem is not there, or not any more. */
    @Transactional
    public void end(AlertKind kind) {
        alertRepository.findByKindAndEndedAtIsNull(kind).ifPresent(Alert::end);
    }

    /** EmailJob sends the emails a few seconds later. */
    private void sendToAdmins(String subject, AlertKind kind, String text) {
        for (String adminId : userClient.getAdminIds()) {
            emailRepository.save(new Email(adminId, subject, text + "\n\n" + websiteUrl + kind.getPage()));
        }
    }

    /** onlyOpen: only the problems that are still there. */
    @Transactional(readOnly = true)
    public Page<Alert> list(boolean onlyOpen, int page, int size) {
        PageRequest pageRequest = PageRequest.of(page, size, Sort.by("id").descending());
        return onlyOpen ? alertRepository.findByEndedAtIsNull(pageRequest) : alertRepository.findAll(pageRequest);
    }
}
