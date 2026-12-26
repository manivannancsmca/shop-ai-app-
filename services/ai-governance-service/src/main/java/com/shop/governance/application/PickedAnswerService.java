package com.shop.governance.application;

import com.shop.events.AnswerPickedEvent;
import com.shop.governance.domain.NotFoundException;
import com.shop.governance.domain.PickedAnswer;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Most customers never click "not helpful". So we also look at some answers that nobody complained about.
 * They show how good the assistant really is.
 */
@Service
public class PickedAnswerService {

    private final PickedAnswerRepository pickedAnswerRepository;
    private final SafetyFinder safetyFinder;

    public PickedAnswerService(PickedAnswerRepository pickedAnswerRepository, SafetyFinder safetyFinder) {
        this.pickedAnswerRepository = pickedAnswerRepository;
        this.safetyFinder = safetyFinder;
    }

    /** If the event comes twice, the second one must not remove the decision of the admin. */
    @Transactional
    public void save(AnswerPickedEvent event) {
        if (!pickedAnswerRepository.existsById(event.getEventId())) {
            pickedAnswerRepository.save(new PickedAnswer(event));
        }
    }

    /** good is null for the answers that nobody checked yet. */
    @Transactional(readOnly = true)
    public PickedAnswers list(String text, Boolean good, int page, int size) {
        Page<PickedAnswer> answers = load(safetyFinder.findPickedAnswers(text, good, PageRequest.of(page, size)));
        return new PickedAnswers(answers, pickedAnswerRepository.countByGood(true),
                pickedAnswerRepository.countByGood(false));
    }

    /** The database gives them in any order, so we put them in the order of the ids. */
    private Page<PickedAnswer> load(Page<String> ids) {
        Map<String, PickedAnswer> answers = pickedAnswerRepository.findAllById(ids.getContent()).stream()
                .collect(Collectors.toMap(PickedAnswer::getEventId, Function.identity()));
        return ids.map(answers::get);
    }

    @Transactional
    public void decide(String id, boolean good) {
        pickedAnswerRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("There is no answer with this id."))
                .decide(good);
    }

    public record PickedAnswers(Page<PickedAnswer> answers, long good, long bad) {
    }
}
