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
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** What the checks of the assistant stopped, and which answers the customers did not like. */
@Service
public class SafetyService {

    private static final Sort NEWEST_FIRST = Sort.by(Sort.Direction.DESC, "occurredAt", "eventId");

    private final GuardrailBlockRepository blockRepository;
    private final AnswerRatingRepository ratingRepository;
    private final SafetyFinder safetyFinder;

    public SafetyService(GuardrailBlockRepository blockRepository, AnswerRatingRepository ratingRepository,
                         SafetyFinder safetyFinder) {
        this.blockRepository = blockRepository;
        this.ratingRepository = ratingRepository;
        this.safetyFinder = safetyFinder;
    }

    @Transactional
    public void save(GuardrailEvent event) {
        if (!blockRepository.existsById(event.getEventId())) { // Kafka can deliver an event twice
            GuardrailBlock saved = blockRepository.saveAndFlush(new GuardrailBlock(event));
            safetyFinder.addBlock(saved.getEventId(), saved.getSearchText());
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
    public Found<GuardrailBlock> listBlocks(String text, String guardrail, ListOptions options, int page, int size) {
        return load(safetyFinder.findBlocks(text, guardrail, options, page, size));
    }

    /** The database gives them in any order, so we put them in the order of the ids. */
    private Found<GuardrailBlock> load(Found<String> found) {
        Map<String, GuardrailBlock> blocks = blockRepository.findAllById(found.rows()).stream()
                .collect(Collectors.toMap(GuardrailBlock::getEventId, Function.identity()));
        return found.withRows(found.rows().stream().map(blocks::get).toList());
    }

    /** Only the answers that were not helpful. */
    @Transactional(readOnly = true)
    public Page<AnswerRating> listFlaggedAnswers(String text, boolean checked, ListOptions options, int page, int size) {
        return ratingRepository.findAll(SafetyFilter.flaggedAnswers(text, checked).and(options.onTheseDays("occurredAt")),
                PageRequest.of(page, size, options.toSort(NEWEST_FIRST, "eventId", "occurredAt")));
    }

    @Transactional
    public void checkAnswer(String id) {
        ratingRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("There is no answer with this id."))
                .check();
    }
}
