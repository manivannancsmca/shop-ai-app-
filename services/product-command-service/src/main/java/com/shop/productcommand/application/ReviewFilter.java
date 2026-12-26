package com.shop.productcommand.application;

import com.shop.productcommand.domain.Review;
import com.shop.productcommand.domain.ReviewStatus;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

/** The search in the review list of the admin. */
final class ReviewFilter {

    private ReviewFilter() {
    }

    /**
     * Every word must be in the text, or in the name or SKU of the product. A part of a word is enough.
     * An empty text finds every review. A null status means every status.
     */
    static Specification<Review> of(String text, ReviewStatus status) {
        return (review, query, builder) -> {
            List<Predicate> rules = new ArrayList<>();
            for (String word : ProductFilter.splitWords(text)) {
                Path<Object> product = review.get("product");
                String part = "%" + ProductFilter.escape(word) + "%";
                rules.add(builder.or(
                        builder.like(review.get("text"), part, '!'),
                        builder.like(product.get("name"), part, '!'),
                        builder.like(product.get("sku"), part, '!')));
            }
            if (status != null) {
                rules.add(builder.equal(review.get("status"), status));
            }
            return builder.and(rules.toArray(new Predicate[0]));
        };
    }
}
