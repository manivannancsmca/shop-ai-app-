package com.shop.productcommand.domain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ReviewTest {

    private static final Product PRODUCT =
            new Product("GRO-1", "Milk", "", "Amul", null, BigDecimal.TEN, Map.of());

    @Test
    void ratingMustBeOneToFive() {
        assertThrows(BusinessRuleException.class, () -> new Review(PRODUCT, "customer-1", 0, "Bad"));
        assertThrows(BusinessRuleException.class, () -> new Review(PRODUCT, "customer-1", 6, "Great"));
        assertEquals(5, new Review(PRODUCT, "customer-1", 5, "Great").getRating());
    }

    @Test
    void hiddenReviewStaysHiddenWhenTheCustomerChangesIt() {
        Review review = new Review(PRODUCT, "customer-1", 1, "Bad words");
        review.hide();

        review.change(2, "Other bad words");

        assertEquals("Other bad words", review.getText());
        assertEquals(ReviewStatus.HIDDEN, review.getStatus());
    }

    @Test
    void aDeletedTextCannotBeShown() {
        Review review = new Review(PRODUCT, "customer-1", 1, "Bad words");
        review.hide();
        review.deleteText();

        assertThrows(BusinessRuleException.class, review::show);

        review.change(4, "Good milk");
        review.show();
        assertEquals(ReviewStatus.VISIBLE, review.getStatus());
    }
}
