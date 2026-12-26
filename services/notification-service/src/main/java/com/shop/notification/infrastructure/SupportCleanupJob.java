package com.shop.notification.infrastructure;

import com.shop.notification.application.SupportService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Deletes answered questions after some months, because customers can write personal data into them. */
@Component
public class SupportCleanupJob {

    private final SupportService supportService;

    public SupportCleanupJob(SupportService supportService) {
        this.supportService = supportService;
    }

    @Scheduled(fixedDelayString = "1h")
    public void deleteOldQuestions() {
        supportService.deleteOld();
    }
}
