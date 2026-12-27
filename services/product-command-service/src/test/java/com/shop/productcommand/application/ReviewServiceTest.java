package com.shop.productcommand.application;

import com.shop.events.OrderEvent;
import com.shop.events.OrderEventItem;
import com.shop.productcommand.domain.BusinessRuleException;
import com.shop.productcommand.domain.Product;
import com.shop.productcommand.domain.Review;
import com.shop.productcommand.domain.ReviewStatus;
import com.shop.productcommand.domain.VerifiedPurchase;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ReviewServiceTest {

    private static final Product PRODUCT =
            new Product("GRO-1", "Milk", "", "Amul", null, BigDecimal.TEN, Map.of());

    private final ReviewRepository reviewRepository = mock(ReviewRepository.class);
    private final VerifiedPurchaseRepository purchaseRepository = mock(VerifiedPurchaseRepository.class);
    private final ReviewService reviewService =
            new ReviewService(reviewRepository, purchaseRepository, mock(ProductRepository.class),
                    mock(ReviewFinder.class));

    @Test
    void deliveredOrderIsRememberedOnlyOncePerProduct() {
        when(purchaseRepository.existsByCustomerIdAndProductId("customer-1", 1L)).thenReturn(true);

        reviewService.orderDelivered(deliveredOrder(1L, 2L));

        // Product 1 is already there, so only product 2 is saved
        ArgumentCaptor<VerifiedPurchase> saved = ArgumentCaptor.forClass(VerifiedPurchase.class);
        verify(purchaseRepository).save(saved.capture());
        assertEquals("customer-1", saved.getValue().getCustomerId());
        assertEquals(2L, saved.getValue().getProductId());
    }

    @Test
    void customerWhoDidNotReceiveTheProductCannotReviewIt() {
        BusinessRuleException error = assertThrows(BusinessRuleException.class,
                () -> reviewService.saveReview("customer-1", 1L, 5, "Great"));

        assertEquals("NOT_RECEIVED", error.getCode());
        verify(reviewRepository, never()).save(any());
    }

    @Test
    void secondReviewChangesTheFirstOne() {
        Review first = new Review(PRODUCT, "customer-1", 5, "Great");
        when(purchaseRepository.existsByCustomerIdAndProductId("customer-1", 1L)).thenReturn(true);
        when(reviewRepository.findByProductIdAndCustomerId(1L, "customer-1")).thenReturn(Optional.of(first));

        reviewService.saveReview("customer-1", 1L, 2, "It broke");

        assertEquals(2, first.getRating());
        assertEquals("It broke", first.getText());
        verify(reviewRepository, never()).save(any());
    }

    @Test
    void withTheSameStarsTheNewestReviewIsFirst() {
        assertEquals("updatedAt: DESC,id: DESC", ReviewSort.NEWEST_FIRST.toSort().toString());
        assertEquals("rating: DESC,updatedAt: DESC,id: DESC", ReviewSort.BEST_FIRST.toSort().toString());
        assertEquals("rating: ASC,updatedAt: DESC,id: DESC", ReviewSort.WORST_FIRST.toSort().toString());
    }

    @Test
    void theStarFilterUsesTheNumberThatTheCustomerSees() {
        when(reviewRepository.findAllRatings(ReviewStatus.VISIBLE)).thenReturn(List.of(
                new RatingSummary(1L, 5, 1), new RatingSummary(2L, 3.96, 50), new RatingSummary(3L, 3.9, 10)));

        assertEquals(List.of(1L, 2L), reviewService.findRatedProducts(4)); // 3.96 is shown as 4.0
    }

    @Test
    void aCustomerCanDeleteTheOwnReview() {
        Review review = new Review(PRODUCT, "customer-1", 5, "Great");
        when(reviewRepository.findByProductIdAndCustomerId(1L, "customer-1")).thenReturn(Optional.of(review));

        reviewService.deleteOwnReview("customer-1", 1L);

        verify(reviewRepository).delete(review);
        assertThrows(NotFoundException.class, () -> reviewService.deleteOwnReview("customer-2", 1L));
    }

    /** Otherwise the customer could write the same text again, and everybody would see it. */
    @Test
    void aHiddenReviewLosesItsTextButStaysHidden() {
        Review review = new Review(PRODUCT, "customer-1", 1, "Bad words");
        review.hide();
        when(reviewRepository.findByProductIdAndCustomerId(1L, "customer-1")).thenReturn(Optional.of(review));

        when(purchaseRepository.existsByCustomerIdAndProductId("customer-1", 1L)).thenReturn(true);

        reviewService.deleteOwnReview("customer-1", 1L);

        assertEquals("", review.getText());
        verify(reviewRepository, never()).delete(any(Review.class));
        assertThrows(NotFoundException.class, () -> reviewService.deleteOwnReview("customer-1", 1L)); // it is gone

        reviewService.saveReview("customer-1", 1L, 1, "Bad words");
        assertEquals(ReviewStatus.HIDDEN, review.getStatus());
    }

    @Test
    void adminCannotChangeAnOldVersion() {
        Review review = new Review(PRODUCT, "customer-1", 1, "Text");
        ReflectionTestUtils.setField(review, "version", 3L); // normally the database sets this
        when(reviewRepository.findById(9L)).thenReturn(Optional.of(review));

        BusinessRuleException error = assertThrows(BusinessRuleException.class, () -> reviewService.show(9L, 2L));

        assertEquals("STALE_VERSION", error.getCode());
    }

    private OrderEvent deliveredOrder(Long... productIds) {
        List<OrderEventItem> items = List.of(productIds).stream().map(id -> new OrderEventItem(id, 1)).toList();
        return new OrderEvent("event-1", "OrderDelivered", Instant.now(), 7L, "customer-1",
                new BigDecimal("100.0000"), "INR", items, null, null, null, null, 0, null);
    }
}
