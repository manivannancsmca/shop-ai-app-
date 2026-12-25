package com.shop.governance.api;

import com.shop.governance.domain.AnswerRating;
import org.springframework.data.domain.Page;

import java.time.Instant;
import java.util.List;

public record FlaggedAnswerPageResponse(List<FlaggedAnswerResponse> answers, int page, int size, long total) {

    public record FlaggedAnswerResponse(String id, Instant occurredAt, String reason, String question, String answer,
                                        boolean checked) {
    }

    public static FlaggedAnswerPageResponse from(Page<AnswerRating> result) {
        List<FlaggedAnswerResponse> answers = result.getContent().stream()
                .map(rating -> new FlaggedAnswerResponse(rating.getEventId(), rating.getOccurredAt(),
                        rating.getReason(), rating.getQuestion(), rating.getAnswer(), rating.isChecked()))
                .toList();
        return new FlaggedAnswerPageResponse(answers, result.getNumber(), result.getSize(), result.getTotalElements());
    }
}
