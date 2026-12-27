package com.shop.productcommand.application;

import com.shop.events.OrderEvent;
import com.shop.events.OrderEventItem;
import com.shop.productcommand.domain.BusinessRuleException;
import com.shop.productcommand.domain.Product;
import com.shop.productcommand.domain.Review;
import com.shop.productcommand.domain.ReviewStatus;
import com.shop.productcommand.domain.VerifiedPurchase;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Product reviews. Only a customer who received the product can write one. */
@Service
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final VerifiedPurchaseRepository verifiedPurchaseRepository;
    private final ProductRepository productRepository;
    private final ReviewFinder reviewFinder;

    public ReviewService(ReviewRepository reviewRepository,
                         VerifiedPurchaseRepository verifiedPurchaseRepository,
                         ProductRepository productRepository,
                         ReviewFinder reviewFinder) {
        this.reviewRepository = reviewRepository;
        this.verifiedPurchaseRepository = verifiedPurchaseRepository;
        this.productRepository = productRepository;
        this.reviewFinder = reviewFinder;
    }

    /**
     * Remembers who received which product.
     * Kafka can deliver an event twice, and a customer can buy a product twice. One row is enough,
     * so we check the row itself and need no table with event ids here.
     */
    @Transactional
    public void orderDelivered(OrderEvent event) {
        String customerId = event.getCustomerId();
        for (OrderEventItem item : event.getItems()) {
            if (!canReview(customerId, item.getProductId())) {
                verifiedPurchaseRepository.save(
                        new VerifiedPurchase(customerId, item.getProductId(), event.getOccurredAt()));
            }
        }
    }

    public boolean canReview(String customerId, Long productId) {
        return verifiedPurchaseRepository.existsByCustomerIdAndProductId(customerId, productId);
    }

    /** Writes a new review, or changes the review this customer already wrote. */
    @Transactional
    public Review saveReview(String customerId, Long productId, int rating, String text) {
        if (!canReview(customerId, productId)) {
            throw new BusinessRuleException("NOT_RECEIVED",
                    "You can write a review after you bought and received this product.");
        }
        Optional<Review> oldReview = findOwnReview(customerId, productId);
        if (oldReview.isPresent()) {
            Review review = oldReview.get();
            review.change(rating, text);
            reviewFinder.updateReview(review.getId(), review.getSearchText());
            return review;
        }
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new NotFoundException("Product " + productId + " was not found."));
        Review review = reviewRepository.save(new Review(product, customerId, rating, text));
        reviewFinder.updateReview(review.getId(), review.getSearchText());
        reviewFinder.updateProduct(productId, product.toSearchText());
        return review;
    }

    /**
     * After this the customer can write a new one. From a hidden review we delete only the text and keep the row.
     * Without the row, the customer could send the same text again, and everybody would see it.
     */
    @Transactional
    public void deleteOwnReview(String customerId, Long productId) {
        Review review = findOwnReview(customerId, productId)
                .filter(Review::hasText)
                .orElseThrow(() -> new NotFoundException("You have no review for product " + productId + "."));
        reviewFinder.updateReview(review.getId(), new byte[0]); // no text, so its words leave the search too
        if (review.getStatus() == ReviewStatus.HIDDEN) {
            review.deleteText();
        } else {
            reviewRepository.delete(review);
        }
    }

    public Optional<Review> findOwnReview(String customerId, Long productId) {
        return reviewRepository.findByProductIdAndCustomerId(productId, customerId);
    }

    public Page<Review> listVisibleReviews(Long productId, ReviewSort sort, int page, int size) {
        return reviewRepository.findByProductIdAndStatus(
                productId, ReviewStatus.VISIBLE, PageRequest.of(page, size, sort.toSort()));
    }

    /** Hidden reviews do not count. A product without reviews is missing in the result. */
    public List<RatingSummary> getRatings(List<Long> productIds) {
        return reviewRepository.findRatings(productIds, ReviewStatus.VISIBLE);
    }

    /** For the order "Best rated" of the search. */
    public List<RatingSummary> getAllRatings() {
        return reviewRepository.findAllRatings(ReviewStatus.VISIBLE);
    }

    /** The products with at least so many stars. We compare the rounded number, because the customer sees this one. */
    public List<Long> findRatedProducts(int minRating) {
        return getAllRatings().stream()
                .filter(rating -> rating.averageRating() >= minRating)
                .map(RatingSummary::productId)
                .toList();
    }

    /** For the admin, see ReviewFinder. A null status means all reviews. */
    @Transactional(readOnly = true)
    public Found<Review> listReviews(String text, ReviewStatus status, ListOptions options, int page, int size) {
        Found<Long> found = reviewFinder.find(text, status, options, page, size);
        // The database gives them in any order, so we put them in the order of the ids
        Map<Long, Review> reviews = reviewRepository.findAllById(found.rows()).stream()
                .collect(Collectors.toMap(Review::getId, Function.identity()));
        return found.withRows(found.rows().stream().map(reviews::get).toList());
    }

    @Transactional
    public Review hide(Long id, Long version) {
        Review review = findForChange(id, version);
        review.hide();
        return reviewRepository.saveAndFlush(review); // flush now, so the answer has the new version
    }

    @Transactional
    public Review show(Long id, Long version) {
        Review review = findForChange(id, version);
        review.show();
        return reviewRepository.saveAndFlush(review);
    }

    private Review findForChange(Long id, Long version) {
        Review review = reviewRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Review " + id + " was not found."));
        if (!review.getVersion().equals(version)) {
            throw new BusinessRuleException("STALE_VERSION", "This review was just changed. Please read it again.");
        }
        return review;
    }
}
