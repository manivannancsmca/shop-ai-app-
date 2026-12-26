package com.shop.productcommand.api;

import com.shop.productcommand.application.Found;
import com.shop.productcommand.application.ListOptions;
import com.shop.productcommand.application.ReviewService;
import com.shop.productcommand.domain.Review;
import com.shop.productcommand.domain.ReviewStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** An admin can hide a bad review, but never change its text or its stars. */
@RestController
@RequestMapping("/api/admin/reviews")
public class AdminReviewController {

    private final ReviewService reviewService;

    public AdminReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    /** q: words of the review or the product. */
    @GetMapping
    public AdminReviewPageResponse list(@RequestParam(defaultValue = "") @Size(max = 200) String q,
                                        @RequestParam(required = false) ReviewStatus status,
                                        @ParameterObject ListOptions options,
                                        @RequestParam(defaultValue = "0") @Min(0) int page,
                                        @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        Found<Review> result = reviewService.listReviews(q, status, options, page, size);
        List<AdminReviewResponse> reviews = result.rows().stream().map(AdminReviewResponse::from).toList();
        return new AdminReviewPageResponse(reviews, page, size, result.total(), result.hasMore());
    }

    @PostMapping("/{id}/hide")
    public AdminReviewResponse hide(@PathVariable Long id, @Valid @RequestBody VersionRequest request) {
        return AdminReviewResponse.from(reviewService.hide(id, request.version()));
    }

    @PostMapping("/{id}/show")
    public AdminReviewResponse show(@PathVariable Long id, @Valid @RequestBody VersionRequest request) {
        return AdminReviewResponse.from(reviewService.show(id, request.version()));
    }
}
