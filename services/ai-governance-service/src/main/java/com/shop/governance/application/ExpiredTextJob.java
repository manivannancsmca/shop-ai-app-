package com.shop.governance.application;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;

/**
 * Texts of customers must not stay forever. We hide emails and numbers, but a name can still be inside.
 * The calls of the tools have no texts, so we keep them longer: a problem is often found months later.
 */
@Component
public class ExpiredTextJob {

    private static final Logger log = LoggerFactory.getLogger(ExpiredTextJob.class);

    private static final Duration KEEP_FOR = Duration.ofDays(30);
    private static final Duration KEEP_TOOL_CALLS_FOR = Duration.ofDays(365);

    private final GuardrailBlockRepository blockRepository;
    private final AnswerRatingRepository ratingRepository;
    private final PickedAnswerRepository pickedAnswerRepository;
    private final ToolCallRepository toolCallRepository;
    private final SafetyFinder safetyFinder;

    public ExpiredTextJob(GuardrailBlockRepository blockRepository, AnswerRatingRepository ratingRepository,
                          PickedAnswerRepository pickedAnswerRepository, ToolCallRepository toolCallRepository,
                          SafetyFinder safetyFinder) {
        this.blockRepository = blockRepository;
        this.ratingRepository = ratingRepository;
        this.pickedAnswerRepository = pickedAnswerRepository;
        this.toolCallRepository = toolCallRepository;
        this.safetyFinder = safetyFinder;
    }

    @Scheduled(fixedDelayString = "${governance.delete-old-texts-every}")
    @Transactional
    public void deleteOldTexts() {
        Instant time = Instant.now().minus(KEEP_FOR);
        int deleted = blockRepository.deleteOlderThan(time) + ratingRepository.deleteOlderThan(time)
                + pickedAnswerRepository.deleteOlderThan(time);
        if (deleted > 0) {
            log.info("Deleted {} old texts", deleted);
        }
        int deletedCalls = toolCallRepository.deleteOlderThan(Instant.now().minus(KEEP_TOOL_CALLS_FOR));
        if (deleted + deletedCalls > 0) {
            safetyFinder.deleteUnusedWords();
        }
    }
}
