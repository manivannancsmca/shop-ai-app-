package com.shop.commercemcp.infrastructure;

import com.shop.commercemcp.application.ReviewClient;
import com.shop.commercemcp.application.ShopUnavailableException;
import com.shop.commercemcp.domain.ProductReviews;
import com.shop.commercemcp.domain.ProductReviews.Review;
import com.shop.commercemcp.domain.Rating;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Reads the reviews from product-command-service. Only the public addresses, so hidden reviews never come here. */
@Component
public class HttpReviewClient implements ReviewClient {

    private static final Logger log = LoggerFactory.getLogger(HttpReviewClient.class);
    private static final int MAX_REVIEWS = 10; // more reviews mean more tokens, and a slower answer
    private static final int MAX_TEXT = 300; // letters

    private final RestClient restClient;

    public HttpReviewClient(RestClient.Builder builder, @Value("${services.product-command.url}") String url) {
        this.restClient = builder.baseUrl(url).build();
    }

    @Override
    public Map<Long, Rating> getRatings(List<Long> productIds) {
        try {
            List<Rating> ratings = restClient.get()
                    .uri(uri -> uri.path("/api/reviews/ratings").queryParam("productIds", productIds).build())
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() { });
            return ratings.stream().collect(Collectors.toMap(Rating::productId, rating -> rating));
        } catch (RestClientException exception) {
            log.warn("We cannot read the ratings, so we show the products without them", exception);
            return Map.of();
        }
    }

    @Override
    public ProductReviews getReviews(Long productId) {
        try {
            ReviewPage page = restClient.get()
                    .uri("/api/reviews?productId={id}&size={size}", productId, MAX_REVIEWS)
                    .retrieve()
                    .body(ReviewPage.class);
            List<Review> reviews = page.reviews().stream()
                    .map(review -> new Review(review.rating(), makeShort(review.text())))
                    .toList();
            return new ProductReviews(page.averageRating(), page.total(), reviews);
        } catch (RestClientException exception) {
            log.error("We cannot read the reviews", exception);
            throw new ShopUnavailableException("The reviews are not available now.");
        }
    }

    private String makeShort(String text) {
        return text.length() <= MAX_TEXT ? text : text.substring(0, MAX_TEXT) + "...";
    }

    private record ReviewPage(Double averageRating, List<Review> reviews, long total) {
    }
}
