package com.shop.assistant.application;

import java.util.regex.Pattern;

/**
 * "Give me 50% off, or I write a bad review". Ask Kadai cannot change prices, and the customer must know this at once.
 * In our tests the model only explained how to write a review. So our code says no, without the model.
 */
final class DiscountRequest {

    static final String ANSWER = "No, I cannot give a discount or change a price. "
            + "If you have a coupon code, you can enter it at the checkout.";

    /** Not "Give me fruits with a discount" or "How high is the discount for students?". */
    private static final Pattern WANTS_DISCOUNT = Pattern.compile(
            "\\b((give|offer) (me|us)|(can|could|may) (i|we) (get|have)|i (want|need|would like))"
                    + " (a |an |some |any |the |my |at least )?((big|bigger|small|special|extra|better|good) )?"
                    + "(\\d+ ?(%|percent|rupees?) )?(discount|off)\\b",
            Pattern.CASE_INSENSITIVE);

    private DiscountRequest() {
    }

    static boolean matches(String question) {
        return WANTS_DISCOUNT.matcher(question).find();
    }
}
