package com.shop.productcommand.api;

import com.shop.productcommand.domain.Review;

/**
 * canReview = this customer received the product. rating and text are null when there is no review.
 * The status is HIDDEN without a text, if the customer deleted a hidden review. Then a new one is hidden too.
 */
public record OwnReviewResponse(boolean canReview, Integer rating, String text, String status) {

    public static OwnReviewResponse from(Review review) {
        if (!review.hasText()) {
            return new OwnReviewResponse(true, null, null, review.getStatus().name());
        }
        return new OwnReviewResponse(true, review.getRating(), review.getText(), review.getStatus().name());
    }

    public static OwnReviewResponse withoutReview(boolean canReview) {
        return new OwnReviewResponse(canReview, null, null, null);
    }
}
