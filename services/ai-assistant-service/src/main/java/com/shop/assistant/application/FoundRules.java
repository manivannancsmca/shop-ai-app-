package com.shop.assistant.application;

import com.shop.assistant.domain.Evidence;

import java.util.List;

/** The parts of our documents that fit a question. earlierQuestions is empty if the question makes sense alone. */
public record FoundRules(String question, String earlierQuestions, List<Evidence> evidence) {

    /** Everything the model may use for its answer. */
    public String allText() {
        StringBuilder text = new StringBuilder(question + " " + earlierQuestions);
        evidence.forEach(part -> text.append("\n").append(part.section()).append("\n").append(part.text()));
        return text.toString();
    }
}
