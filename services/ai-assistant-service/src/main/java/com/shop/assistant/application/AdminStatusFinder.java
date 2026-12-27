package com.shop.assistant.application;

import com.shop.assistant.domain.AdminTopic;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Finds the filter for a list: "Which orders are shipped?" -> SHIPPED. The names are the same as in our APIs.
 * The order of the lines is important: "not delivered yet" must come before "delivered".
 */
final class AdminStatusFinder {

    private AdminStatusFinder() {
    }

    /** Returns null if the admin wants the complete list. */
    static String find(AdminTopic topic, String question) {
        String text = question.toLowerCase(Locale.ROOT);
        return switch (topic) {
            case ORDERS -> findOrderStatus(text);
            case RETURNS -> findReturnStatus(text);
            case PAYMENTS -> findPaymentStatus(text);
            case PRODUCTS -> findProductStatus(text);
            case STOCK -> has(text, "low|out|empty|sold out|buy|need|supplier|enough|missing|less|few") ? "LOW" : null;
            case CUSTOMERS -> has(text, "block(ed)?|locked") ? "BLOCKED" : null;
            case QUESTIONS -> has(text, "open|not|unanswered|wait(s|ing)?|need(s)?|reply|new") ? "OPEN" : null;
            case REVIEWS -> findReviewStatus(text);
            default -> null;
        };
    }

    private static String findOrderStatus(String text) {
        if (has(text, "stuck|hang(s|ing)?|lost")) return "STUCK";
        if (has(text, "not (yet )?(paid|payed)|unpaid|wait(s|ing)? for (the )?payment")) return "STOCK_RESERVED";
        if (has(text, "refund(s)? (is |are )?(not|open|started)|open refunds?")) return "REFUND_PENDING";
        if (has(text, "refund(ed|s)?")) return "REFUNDED";
        if (has(text, "cancel(l)?ed")) return "CANCELLED";
        if (has(text, "(are|is|already) packed|wait(s|ing)? for (the |a )?courier|packed(,)? (but|and) not")) return "PACKED";
        if (has(text, "not (yet )?(packed|shipped|sent)|pack(ed)?|to ship|be (shipped|sent)|confirmed|paid")) return "CONFIRMED";
        if (has(text, "not (yet )?(delivered|arrived)|shipped|sent|on (the|their|its) (way|road)")) return "SHIPPED";
        if (has(text, "delivered|arrived")) return "DELIVERED";
        return null;
    }

    private static String findReturnStatus(String text) {
        if (has(text, "refused|rejected")) return "REFUSED";
        if (has(text, "on (the|their|its) way|accepted")) return "ACCEPTED";
        if (has(text, "open|new|wait(s|ing)?|decide|accept|want(s)?|requested")) return "REQUESTED";
        if (has(text, "refunded|finished")) return "REFUNDED";
        return null;
    }

    private static String findPaymentStatus(String text) {
        if (has(text, "without (an )?answer|unknown|no answer")) return "UNKNOWN";
        if (has(text, "refund.*(not|open|started|pending)|open refunds?|way back")) return "REFUND_PENDING";
        if (has(text, "refund(ed|s)?|(pay|paid|went|sent|give|gave) .*back")) return "REFUNDED";
        if (has(text, "fail(ed|s)?|not work|could not|wrong|error|declined")) return "FAILED";
        if (has(text, "cancel(l)?ed")) return "CANCELLED";
        return null;
    }

    private static String findProductStatus(String text) {
        if (has(text, "draft(s)?|not (yet )?published|unpublished|nobody")) return "DRAFT";
        if (has(text, "retired|no longer|not .*any ?more|old")) return "RETIRED";
        if (has(text, "published")) return "PUBLISHED";
        return null;
    }

    /** BAD is not a status of a review: the website looks for one or two stars. */
    private static String findReviewStatus(String text) {
        if (has(text, "hidden")) return "HIDDEN";
        if (has(text, "bad|worst|negative|one star|(few|two|low|1|2) (star(s)?|rating(s)?)|not like")) return "BAD";
        return null;
    }

    private static boolean has(String text, String words) {
        return Pattern.compile("\\b(" + words + ")\\b").matcher(text).find();
    }
}
