package com.shop.assistant.api;

import com.shop.assistant.domain.Answer;
import com.shop.assistant.domain.ComparisonRow;
import com.shop.assistant.domain.Order;
import com.shop.assistant.domain.Product;
import com.shop.assistant.domain.ProductReviews.Review;
import com.shop.assistant.domain.Source;

import java.util.List;

/** answerId is needed to rate the answer. */
public record AnswerResponse(String answerId, String text, List<Product> products, List<Source> sources, List<Order> orders,
                             List<Review> reviews, String quoteId, String supportDraft, List<ComparisonRow> comparison,
                             boolean signInNeeded, int usedPercent) {

    public static AnswerResponse from(String answerId, Answer answer, int usedPercent) {
        return new AnswerResponse(answerId, answer.text(), answer.products(), answer.sources(), answer.orders(),
                answer.reviews(), answer.quoteId(), answer.supportDraft(), answer.comparison(), answer.signInNeeded(), usedPercent);
    }
}
