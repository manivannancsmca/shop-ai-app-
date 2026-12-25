package com.shop.notification.infrastructure;

import com.shop.notification.application.FailedMessageService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Deletes failed messages after 30 days, because they can contain texts of customers. */
@Component
public class FailedMessageCleanupJob {

    private final FailedMessageService failedMessageService;

    public FailedMessageCleanupJob(FailedMessageService failedMessageService) {
        this.failedMessageService = failedMessageService;
    }

    @Scheduled(fixedDelayString = "1h")
    public void deleteOldMessages() {
        failedMessageService.deleteOld();
    }
}
