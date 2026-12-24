package com.shop.productcommand.api;

import com.shop.productcommand.domain.Review;

/** canReview = this customer received the product. rating and text are null when there is no review yet. */
public record OwnReviewResponse(boolean canReview, Integer rating, String text, String status) {

    public static OwnReviewResponse from(Review review) {
        return new OwnReviewResponse(true, review.getRating(), review.getText(), review.getStatus().name());
    }

    public static OwnReviewResponse withoutReview(boolean canReview) {
        return new OwnReviewResponse(canReview, null, null, null);
    }
}
