package com.shop.governance.application;

import com.shop.events.AnswerRatedEvent;
import com.shop.events.GuardrailEvent;
import com.shop.governance.domain.AnswerRating;
import com.shop.governance.domain.GuardrailBlock;
import com.shop.governance.domain.NotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;

/** What the checks of the assistant stopped, and which answers the customers did not like. */
@Service
public class SafetyService {

    private static final Sort NEWEST_FIRST = Sort.by(Sort.Direction.DESC, "occurredAt", "eventId");

    private final GuardrailBlockRepository blockRepository;
    private final AnswerRatingRepository ratingRepository;

    public SafetyService(GuardrailBlockRepository blockRepository, AnswerRatingRepository ratingRepository) {
        this.blockRepository = blockRepository;
        this.ratingRepository = ratingRepository;
    }

    @Transactional
    public void save(GuardrailEvent event) {
        if (!blockRepository.existsById(event.getEventId())) { // Kafka can deliver an event twice
            blockRepository.save(new GuardrailBlock(event));
        }
    }

    /** If the event comes twice, the second one must not remove the mark "checked" of the admin. */
    @Transactional
    public void save(AnswerRatedEvent event) {
        if (!ratingRepository.existsById(event.getEventId())) {
            ratingRepository.save(new AnswerRating(event));
        }
    }

    @Transactional(readOnly = true)
    public SafetyReport getReport(int days) {
        Instant start = Instant.now().minus(Duration.ofDays(days));
        return new SafetyReport(blockRepository.countSince(start),
                ratingRepository.countByHelpfulAndOccurredAtGreaterThanEqual(true, start),
                ratingRepository.countByHelpfulAndOccurredAtGreaterThanEqual(false, start));
    }

    @Transactional(readOnly = true)
    public Page<GuardrailBlock> listBlocks(String text, String guardrail, int page, int size) {
        return blockRepository.findAll(SafetyFilter.blocks(text, guardrail),
                PageRequest.of(page, size, NEWEST_FIRST));
    }

    /** Only the answers that were not helpful. */
    @Transactional(readOnly = true)
    public Page<AnswerRating> listFlaggedAnswers(String text, boolean checked, int page, int size) {
        return ratingRepository.findAll(SafetyFilter.flaggedAnswers(text, checked),
                PageRequest.of(page, size, NEWEST_FIRST));
    }

    @Transactional
    public void checkAnswer(String id) {
        ratingRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("There is no answer with this id."))
                .check();
    }
}
