package com.shop.notification.application;

import com.shop.notification.domain.AlertKind;
import com.shop.notification.domain.FailedMessageStatus;
import com.shop.notification.domain.SupportStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;

/** Looks for problems every minute. AlertService decides if the admins get an email. */
@Component
public class AlertJob {

    private static final Logger log = LoggerFactory.getLogger(AlertJob.class);

    // In a quiet hour, 1 error in 10 checkouts is already 10%. One error alone is not an alert
    private static final int MIN_CHECKOUT_ERRORS = 3;

    private final StatusClient statusClient;
    private final SupportRequestRepository supportRequestRepository;
    private final FailedMessageRepository failedMessageRepository;
    private final AlertService alertService;
    private final ApplicationCheck applicationCheck;
    private final WaitingMessagesCheck waitingMessagesCheck;
    private final BackupCheck backupCheck;
    private final Duration questionWaits;
    private final int checkoutErrorPercent;

    public AlertJob(StatusClient statusClient, SupportRequestRepository supportRequestRepository,
                    FailedMessageRepository failedMessageRepository, AlertService alertService,
                    ApplicationCheck applicationCheck, WaitingMessagesCheck waitingMessagesCheck,
                    BackupCheck backupCheck,
                    @Value("${alert.question-waits}") Duration questionWaits,
                    @Value("${alert.checkout-error-percent}") int checkoutErrorPercent) {
        this.statusClient = statusClient;
        this.supportRequestRepository = supportRequestRepository;
        this.failedMessageRepository = failedMessageRepository;
        this.alertService = alertService;
        this.applicationCheck = applicationCheck;
        this.waitingMessagesCheck = waitingMessagesCheck;
        this.backupCheck = backupCheck;
        this.questionWaits = questionWaits;
        this.checkoutErrorPercent = checkoutErrorPercent;
    }

    // The first check is not at the start, because the other services perhaps start at the same time
    @Scheduled(initialDelayString = "${alert.check-every}", fixedDelayString = "${alert.check-every}")
    public void checkAll() {
        check("stuck orders", this::checkStuckOrders);
        check("waiting questions", this::checkQuestions);
        check("failed messages", this::checkFailedMessages);
        check("applications", applicationCheck::run);
        check("checkout errors", this::checkCheckouts);
        check("waiting messages", waitingMessagesCheck::run);
        check("backup", backupCheck::run);
        check("AI quality", this::checkAiQuality);
        check("AI money", this::checkAiMoney);
    }

    /** A service that is down must not stop the other checks. An open alert stays open, because we do not know more. */
    private void check(String name, Runnable check) {
        try {
            check.run();
        } catch (RuntimeException exception) {
            log.warn("We could not check: {}. Next try at the next check. Problem: {}", name, exception.getMessage());
        }
    }

    private void checkStuckOrders() {
        long orders = statusClient.countStuckOrders();
        if (orders > 0) {
            alertService.report(AlertKind.STUCK_ORDERS, "Orders that wait too long for another service: " + orders
                    + ". Please check if all applications are running.");
        } else {
            alertService.end(AlertKind.STUCK_ORDERS);
        }
    }

    private void checkQuestions() {
        long questions = supportRequestRepository.countByStatusAndCreatedAtBefore(
                SupportStatus.OPEN, Instant.now().minus(questionWaits));
        if (questions > 0) {
            alertService.report(AlertKind.WAITING_QUESTIONS,
                    "Questions of customers that wait too long for an answer: " + questions + ".");
        } else {
            alertService.end(AlertKind.WAITING_QUESTIONS);
        }
    }

    private void checkFailedMessages() {
        long messages = failedMessageRepository.countByStatus(FailedMessageStatus.OPEN);
        if (messages > 0) {
            alertService.report(AlertKind.FAILED_MESSAGES, "Messages that a service could not handle: " + messages
                    + ". Find the reason first, then send them again.");
        } else {
            alertService.end(AlertKind.FAILED_MESSAGES);
        }
    }

    private void checkCheckouts() {
        Checkouts checkouts = statusClient.countCheckouts();
        boolean tooMany = checkouts.failed() * 100 > checkoutErrorPercent * checkouts.total();
        if (tooMany && checkouts.failed() >= MIN_CHECKOUT_ERRORS) {
            alertService.report(AlertKind.CHECKOUT_ERRORS, "Checkouts that failed in the last minutes: "
                    + checkouts.failed() + " of " + checkouts.total()
                    + ". Please look at the logs of order-service and payment-service.");
        } else {
            alertService.end(AlertKind.CHECKOUT_ERRORS);
        }
    }

    private void checkAiQuality() {
        String weakAreas = statusClient.getWeakAiAreas();
        if (weakAreas.isEmpty()) {
            alertService.end(AlertKind.AI_QUALITY);
        } else {
            alertService.report(AlertKind.AI_QUALITY, "The last quality test did not reach the target in: " + weakAreas
                    + ". Please look at the failed questions.");
        }
    }

    /** Only the highest level counts. So a jump from 40% to 85% sends one email and not two. */
    private void checkAiMoney() {
        int percent = statusClient.getUsedAiPercent();
        reportOrEnd(AlertKind.AI_MONEY_50, percent >= 50 && percent < 80, percent);
        reportOrEnd(AlertKind.AI_MONEY_80, percent >= 80 && percent < 100, percent);
        reportOrEnd(AlertKind.AI_MONEY_100, percent >= 100, percent);
    }

    private void reportOrEnd(AlertKind kind, boolean isProblem, int percent) {
        if (isProblem) {
            alertService.report(kind, "Used today: " + percent
                    + "%. At 100%, Ask Kadai is off until midnight. The shop still works.");
        } else {
            alertService.end(kind);
        }
    }
}
