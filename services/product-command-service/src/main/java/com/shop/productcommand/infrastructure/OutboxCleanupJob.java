package com.shop.productcommand.infrastructure;

import com.shop.productcommand.application.OutboxEventRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;

/** Deletes old outbox rows, so the table does not grow forever. */
@Component
public class OutboxCleanupJob {

    private static final Logger log = LoggerFactory.getLogger(OutboxCleanupJob.class);

    private final OutboxEventRepository outboxEventRepository;

    public OutboxCleanupJob(OutboxEventRepository outboxEventRepository) {
        this.outboxEventRepository = outboxEventRepository;
    }

    @Scheduled(cron = "0 0 3 * * *") // every day at 03:00
    @Transactional
    public void deleteOldEvents() {
        Instant sevenDaysAgo = Instant.now().minus(Duration.ofDays(7));
        int deleted = outboxEventRepository.deleteOlderThan(sevenDaysAgo);
        log.info("Deleted {} old outbox events", deleted);
    }
}
