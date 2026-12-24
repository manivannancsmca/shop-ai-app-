package com.shop.assistant.api;

import com.shop.assistant.domain.Answer;
import com.shop.assistant.domain.Product;

import java.util.List;

public record AnswerResponse(String text, List<Product> products, int usedPercent) {

    public static AnswerResponse from(Answer answer, int usedPercent) {
        return new AnswerResponse(answer.text(), answer.products(), usedPercent);
    }
}
