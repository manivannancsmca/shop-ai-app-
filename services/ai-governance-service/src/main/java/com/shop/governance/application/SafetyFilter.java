package com.shop.governance.application;

import com.shop.governance.domain.AnswerRating;
import com.shop.governance.domain.GuardrailBlock;
import com.shop.governance.domain.PickedAnswer;
import com.shop.governance.domain.ToolCall;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.Arrays;
import java.util.List;
import java.util.function.Function;

/** The search in the lists of the page "AI safety". */
final class SafetyFilter {

    private SafetyFilter() {
    }

    /** guardrail is null for all. */
    static Specification<GuardrailBlock> blocks(String text, String guardrail) {
        return SafetyFilter.<GuardrailBlock>everyWord(text, word -> contains(word, "question", "blockedAnswer"))
                .and(isEqualOrNull("guardrail", guardrail));
    }

    /** Only the answers that were not helpful. */
    static Specification<AnswerRating> flaggedAnswers(String text, boolean checked) {
        return SafetyFilter.<AnswerRating>everyWord(text, word -> contains(word, "question", "answer"))
                .and((answer, query, builder) -> builder.and(builder.isFalse(answer.get("helpful")),
                        builder.equal(answer.get("checked"), checked)));
    }

    /** good is null for the answers that nobody checked yet. */
    static Specification<PickedAnswer> pickedAnswers(String text, Boolean good) {
        return SafetyFilter.<PickedAnswer>everyWord(text, word -> contains(word, "question", "answer"))
                .and((answer, query, builder) -> good == null
                        ? builder.isNull(answer.get("good"))
                        : builder.equal(answer.get("good"), good));
    }

    /** result and customerId are null for all. */
    static Specification<ToolCall> toolCalls(String text, String result, String customerId) {
        return SafetyFilter.<ToolCall>everyWord(text, word -> contains(word, "tool", "customerId", "traceId"))
                .and(isEqualOrNull("result", result))
                .and(isEqualOrNull("customerId", customerId));
    }

    /** Without a value, every row is right. */
    private static <T> Specification<T> isEqualOrNull(String field, String value) {
        return (row, query, builder) ->
                value == null ? builder.conjunction() : builder.equal(row.get(field), value);
    }

    /** Every word must be found, but each one can be in another place. An empty text finds everything. */
    private static <T> Specification<T> everyWord(String text, Function<String, Specification<T>> find) {
        return Specification.allOf(splitWords(text).stream().map(find).toList());
    }

    /** The word is in one of these texts. A part of a word is enough. */
    private static <T> Specification<T> contains(String word, String... fields) {
        return (row, query, builder) -> builder.or(Arrays.stream(fields)
                .map(field -> builder.like(row.get(field), "%" + escape(word) + "%", '!'))
                .toArray(Predicate[]::new));
    }

    static List<String> splitWords(String text) {
        return text.isBlank() ? List.of() : List.of(text.strip().split("\\s+"));
    }

    /** "%" and "_" have a special meaning in "like". With "!" before them, they are normal letters. */
    static String escape(String word) {
        return word.replaceAll("[!%_]", "!$0");
    }
}
