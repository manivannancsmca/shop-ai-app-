package com.shop.governance.api;

import com.shop.governance.application.PickedAnswerService.PickedAnswers;
import com.shop.governance.domain.PickedAnswer;
import org.springframework.data.domain.Page;

import java.time.Instant;
import java.util.List;

/** good and bad: how many answers of the last 30 days the admins found good or bad. */
public record PickedAnswerPageResponse(List<PickedAnswerResponse> answers, long good, long bad, int page, int size,
                                       long total) {

    public record PickedAnswerResponse(String id, Instant occurredAt, String question, String answer, Boolean good) {
    }

    public static PickedAnswerPageResponse from(PickedAnswers result) {
        Page<PickedAnswer> page = result.answers();
        List<PickedAnswerResponse> answers = page.getContent().stream()
                .map(answer -> new PickedAnswerResponse(answer.getEventId(), answer.getOccurredAt(),
                        answer.getQuestion(), answer.getAnswer(), answer.getGood()))
                .toList();
        return new PickedAnswerPageResponse(answers, result.good(), result.bad(), page.getNumber(), page.getSize(),
                page.getTotalElements());
    }
}
