package com.shop.assistant.api;

import com.shop.assistant.domain.RatingReason;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;

/** {"helpful": true}, or {"helpful": false, "reason": "WRONG"} */
public record RatingRequest(@NotNull Boolean helpful, RatingReason reason) {

    @AssertTrue(message = "is needed if the answer was not helpful")
    public boolean isReasonGiven() {
        return helpful == null || helpful || reason != null;
    }
}
