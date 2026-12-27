package com.shop.notification.application;

import com.shop.notification.domain.Alert;
import com.shop.notification.domain.AlertKind;
import com.shop.notification.domain.FailedMessage;
import com.shop.notification.domain.FailedMessageStatus;
import com.shop.notification.domain.SupportRequest;
import com.shop.notification.domain.SupportStatus;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** The search in the lists of the admin: alerts, failed messages and questions. */
final class AdminFilter {

    /** The number that the admin reads for a question, for example "S-12". Not more digits, because the id is a long. */
    private static final Pattern QUESTION_NUMBER = Pattern.compile("S-([0-9]{1,18})", Pattern.CASE_INSENSITIVE);

    /** The admin reads "KD-10001" for an order, but the message has only the 10001. */
    private static final Pattern ORDER_NUMBER = Pattern.compile("KD-([0-9]{1,18})", Pattern.CASE_INSENSITIVE);

    private static final String PRODUCT_TOPIC = "product.events.v1";

    private AdminFilter() {
    }

    /** Searches the title and the text. The title is not in the database, so we look for its kind. */
    static Specification<Alert> alerts(String text, boolean onlyOpen) {
        Specification<Alert> words = everyWord(text, word -> AdminFilter.<Alert>contains(word, "text")
                .or((alert, query, builder) -> alert.get("kind").in(findKinds(word))));
        return onlyOpen ? words.and((alert, query, builder) -> builder.isNull(alert.get("endedAt"))) : words;
    }

    /** status is null for all. */
    static Specification<FailedMessage> failedMessages(String text, FailedMessageStatus status) {
        Specification<FailedMessage> words = everyWord(text, word -> {
            String orderId = findNumber(ORDER_NUMBER, word);
            return orderId == null
                    ? contains(word, "eventType", "service", "problem", "topic", "messageKey")
                    : (message, query, builder) -> builder.and(builder.equal(message.get("messageKey"), orderId),
                            builder.notEqual(message.get("topic"), PRODUCT_TOPIC));
        });
        return status == null ? words : words.and(hasStatus(status));
    }

    /** status is null for all. A number also finds what the customer wrote later in the same conversation. */
    static Specification<SupportRequest> questions(String text, SupportStatus status) {
        Specification<SupportRequest> words = everyWord(text, word -> {
            String id = findNumber(QUESTION_NUMBER, word);
            return id == null
                    ? contains(word, "text", "kadaiAnswer", "answer")
                    : (question, query, builder) -> builder.or(builder.equal(question.get("id"), Long.valueOf(id)),
                            builder.equal(question.get("firstId"), Long.valueOf(id)));
        });
        return status == null ? words : words.and(hasStatus(status));
    }

    static List<AlertKind> findKinds(String word) {
        String lowerWord = word.toLowerCase(Locale.ROOT);
        return Arrays.stream(AlertKind.values())
                .filter(kind -> kind.getTitle().toLowerCase(Locale.ROOT).contains(lowerWord))
                .toList();
    }

    /** Null if the word is something else. */
    private static String findNumber(Pattern pattern, String word) {
        Matcher number = pattern.matcher(word);
        return number.matches() ? number.group(1) : null;
    }

    private static <T> Specification<T> hasStatus(Enum<?> status) {
        return (row, query, builder) -> builder.equal(row.get("status"), status);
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
