package com.shop.governance.application;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;

/** Texts of customers must not stay forever. We hide emails and numbers, but a name can still be inside. */
@Component
public class ExpiredTextJob {

    private static final Logger log = LoggerFactory.getLogger(ExpiredTextJob.class);

    private static final Duration KEEP_FOR = Duration.ofDays(30);

    private final GuardrailBlockRepository blockRepository;
    private final AnswerRatingRepository ratingRepository;

    public ExpiredTextJob(GuardrailBlockRepository blockRepository, AnswerRatingRepository ratingRepository) {
        this.blockRepository = blockRepository;
        this.ratingRepository = ratingRepository;
    }

    @Scheduled(fixedDelayString = "${governance.delete-old-texts-every}")
    @Transactional
    public void deleteOldTexts() {
        Instant time = Instant.now().minus(KEEP_FOR);
        int deleted = blockRepository.deleteOlderThan(time) + ratingRepository.deleteOlderThan(time);
        if (deleted > 0) {
            log.info("Deleted {} old texts", deleted);
        }
    }
}
