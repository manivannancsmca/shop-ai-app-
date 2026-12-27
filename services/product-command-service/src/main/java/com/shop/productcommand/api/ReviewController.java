package com.shop.productcommand.api;

import com.shop.productcommand.application.RatingSummary;
import com.shop.productcommand.application.ReviewService;
import com.shop.productcommand.application.ReviewSort;
import com.shop.productcommand.domain.Review;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Everybody can read reviews. Only a customer who received the product can write one. */
@RestController
@RequestMapping("/api/reviews")
public class ReviewController {

    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @GetMapping
    public ReviewPageResponse list(@RequestParam Long productId,
                                   @RequestParam(defaultValue = "NEWEST_FIRST") ReviewSort sort,
                                   @RequestParam(defaultValue = "0") @Min(0) int page,
                                   @RequestParam(defaultValue = "5") @Min(1) @Max(50) int size) {
        Page<Review> result = reviewService.listVisibleReviews(productId, sort, page, size);
        List<ReviewResponse> reviews = result.getContent().stream().map(ReviewResponse::from).toList();
        List<RatingSummary> ratings = reviewService.getRatings(List.of(productId));
        Double averageRating = ratings.isEmpty() ? null : ratings.getFirst().averageRating();
        return new ReviewPageResponse(averageRating, reviews, page, size, result.getTotalElements());
    }

    /** For the stars on the product cards. A product without reviews is missing in the answer. */
    @GetMapping("/ratings")
    public List<RatingSummary> getRatings(@RequestParam @Size(min = 1, max = 100) List<Long> productIds) {
        return reviewService.getRatings(productIds);
    }

    /** For the order "Best rated" of the search. */
    @GetMapping("/all-ratings")
    public List<RatingSummary> getAllRatings() {
        return reviewService.getAllRatings();
    }

    /** For the star filter of the search: product-query-service asks for the ids. */
    @GetMapping("/rated-products")
    public List<Long> findRatedProducts(@RequestParam @Min(1) @Max(5) int minRating) {
        return reviewService.findRatedProducts(minRating);
    }

    /** The customer id comes from the token. So nobody can write a review for another person. */
    @GetMapping("/mine")
    public OwnReviewResponse getOwn(@AuthenticationPrincipal Jwt login, @RequestParam Long productId) {
        String customerId = login.getSubject();
        return reviewService.findOwnReview(customerId, productId)
                .map(OwnReviewResponse::from)
                .orElseGet(() -> OwnReviewResponse.withoutReview(reviewService.canReview(customerId, productId)));
    }

    @PutMapping("/mine")
    public OwnReviewResponse saveOwn(@AuthenticationPrincipal Jwt login, @Valid @RequestBody SaveReviewRequest request) {
        return OwnReviewResponse.from(reviewService.saveReview(
                login.getSubject(), request.productId(), request.rating(), request.text().strip()));
    }

    @DeleteMapping("/mine")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteOwn(@AuthenticationPrincipal Jwt login, @RequestParam Long productId) {
        reviewService.deleteOwnReview(login.getSubject(), productId);
    }
}
