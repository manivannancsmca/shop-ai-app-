package com.shop.notification.application;

import com.shop.notification.domain.Email;
import com.shop.notification.domain.SupportRequest;
import com.shop.notification.domain.SupportStatus;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/** Tells the admins each morning how many customers wait for an answer. Without an open question, there is no email. */
@Component
public class MorningEmailJob {

    private static final DateTimeFormatter TIME =
            DateTimeFormatter.ofPattern("d MMMM, HH:mm", Locale.ENGLISH).withZone(ZoneId.of("Asia/Kolkata"));

    private final SupportRequestRepository supportRequestRepository;
    private final EmailRepository emailRepository;
    private final UserClient userClient;
    private final String websiteUrl;

    public MorningEmailJob(SupportRequestRepository supportRequestRepository, EmailRepository emailRepository,
                           UserClient userClient, @Value("${alert.website-url}") String websiteUrl) {
        this.supportRequestRepository = supportRequestRepository;
        this.emailRepository = emailRepository;
        this.userClient = userClient;
        this.websiteUrl = websiteUrl;
    }

    /** One transaction: every admin gets the email, or nobody. EmailJob sends it a few seconds later. */
    @Scheduled(cron = "${support.morning-email}", zone = "Asia/Kolkata")
    @Transactional
    public void tellAdmins() {
        SupportRequest oldest = supportRequestRepository.findFirstByStatusOrderByCreatedAt(SupportStatus.OPEN).orElse(null);
        if (oldest == null) {
            return;
        }
        // Not the question itself: a customer can write personal data into it
        String text = "Questions of customers without an answer: " + supportRequestRepository.countByStatus(SupportStatus.OPEN)
                + ". The oldest one is from " + TIME.format(oldest.getCreatedAt()) + ".\n\n"
                + websiteUrl + "/admin/support?status=OPEN";
        List<String> adminIds = userClient.getAdminIds();
        for (String adminId : adminIds) {
            emailRepository.save(new Email(adminId, "Open questions of customers", text));
        }
    }
}
