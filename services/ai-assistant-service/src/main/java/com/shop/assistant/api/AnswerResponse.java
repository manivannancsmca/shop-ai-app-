package com.shop.assistant.api;

import com.shop.assistant.domain.Answer;
import com.shop.assistant.domain.Order;
import com.shop.assistant.domain.Product;
import com.shop.assistant.domain.ProductReviews.Review;
import com.shop.assistant.domain.Source;

import java.util.List;

public record AnswerResponse(String text, List<Product> products, List<Source> sources, List<Order> orders,
                             List<Review> reviews, String quoteId, int usedPercent) {

    public static AnswerResponse from(Answer answer, int usedPercent) {
        return new AnswerResponse(answer.text(), answer.products(), answer.sources(), answer.orders(),
                answer.reviews(), answer.quoteId(), usedPercent);
    }
}
