package com.shop.governance.application;

import com.shop.events.AnswerPickedEvent;
import com.shop.governance.domain.NotFoundException;
import com.shop.governance.domain.PickedAnswer;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Most customers never click "not helpful". So we also look at some answers that nobody complained about.
 * They show how good the assistant really is.
 */
@Service
public class PickedAnswerService {

    private static final Sort NEWEST_FIRST = Sort.by(Sort.Direction.DESC, "occurredAt", "eventId");

    private final PickedAnswerRepository pickedAnswerRepository;

    public PickedAnswerService(PickedAnswerRepository pickedAnswerRepository) {
        this.pickedAnswerRepository = pickedAnswerRepository;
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
    public PickedAnswers list(Boolean good, int page, int size) {
        PageRequest pageRequest = PageRequest.of(page, size, NEWEST_FIRST);
        Page<PickedAnswer> answers = good == null
                ? pickedAnswerRepository.findByGoodIsNull(pageRequest)
                : pickedAnswerRepository.findByGood(good, pageRequest);
        return new PickedAnswers(answers, pickedAnswerRepository.countByGood(true),
                pickedAnswerRepository.countByGood(false));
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
