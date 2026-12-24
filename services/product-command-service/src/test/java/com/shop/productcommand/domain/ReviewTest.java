package com.shop.productcommand.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ReviewTest {

    @Test
    void ratingMustBeOneToFive() {
        assertThrows(BusinessRuleException.class, () -> new Review(null, "customer-1", 0, "Bad"));
        assertThrows(BusinessRuleException.class, () -> new Review(null, "customer-1", 6, "Great"));
        assertEquals(5, new Review(null, "customer-1", 5, "Great").getRating());
    }

    @Test
    void hiddenReviewStaysHiddenWhenTheCustomerChangesIt() {
        Review review = new Review(null, "customer-1", 1, "Bad words");
        review.hide();

        review.change(2, "Other bad words");

        assertEquals("Other bad words", review.getText());
        assertEquals(ReviewStatus.HIDDEN, review.getStatus());
    }
}
