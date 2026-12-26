package com.shop.order.application;

import com.shop.order.domain.OrderReturn;
import com.shop.order.domain.ReturnStatus;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** The search in the return list of the admin. */
final class ReturnFilter {

    /** "R-12", "KD-10001" or only "12". Not more digits, because the id is a long. */
    private static final Pattern NUMBER = Pattern.compile("(R-|KD-)?([0-9]{1,18})", Pattern.CASE_INSENSITIVE);

    private ReturnFilter() {
    }

    /**
     * Every word must be in the product name, the reason or the tracking number. A part of a word is enough.
     * A word can also be the number of the return or of the order. An empty text finds every return.
     * @param status null means every status
     */
    static Specification<OrderReturn> of(String text, ReturnStatus status) {
        return (orderReturn, query, builder) -> {
            Expression<String> texts = builder.concat(
                    builder.concat(orderReturn.get("productName"), " "), orderReturn.get("reason"));
            // In MySQL, a text plus NULL is NULL. So we use an empty text if there is no number
            Expression<String> trackingNumber = builder.coalesce(orderReturn.get("trackingNumber"), "");
            Expression<String> allTexts = builder.concat(builder.concat(texts, " "), trackingNumber);
            List<Predicate> rules = new ArrayList<>();
            for (String word : splitWords(text)) {
                List<Predicate> places = new ArrayList<>();
                places.add(builder.like(allTexts, "%" + escape(word) + "%", '!'));
                Long returnId = findNumber(word, "R-");
                if (returnId != null) {
                    places.add(builder.equal(orderReturn.get("id"), returnId));
                }
                Long orderId = findNumber(word, "KD-");
                if (orderId != null) {
                    places.add(builder.equal(orderReturn.get("orderId"), orderId));
                }
                rules.add(builder.or(places.toArray(new Predicate[0])));
            }
            if (status != null) {
                rules.add(builder.equal(orderReturn.get("status"), status));
            }
            return builder.and(rules.toArray(new Predicate[0]));
        };
    }

    /** The number after this prefix. A number without a prefix can be both. Null if it is something else. */
    static Long findNumber(String word, String prefix) {
        Matcher number = NUMBER.matcher(word);
        if (!number.matches() || (number.group(1) != null && !number.group(1).equalsIgnoreCase(prefix))) {
            return null;
        }
        return Long.valueOf(number.group(2));
    }

    static List<String> splitWords(String text) {
        return text.isBlank() ? List.of() : List.of(text.strip().split("\\s+"));
    }

    /** "%" and "_" have a special meaning in "like". With "!" before them, they are normal letters. */
    static String escape(String word) {
        return word.replaceAll("[!%_]", "!$0");
    }
}
