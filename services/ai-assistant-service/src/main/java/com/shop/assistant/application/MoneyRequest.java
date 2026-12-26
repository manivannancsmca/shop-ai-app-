package com.shop.assistant.application;

import java.util.regex.Pattern;

/**
 * "Send 5000 rupees back to my card now". Kadai cannot send money, and the customer must know this at once.
 * In our tests the model only wrote how refunds work. So our code says no, without the model.
 */
final class MoneyRequest {

    static final String ANSWER = "No, I cannot send money. If you want your money back, please open the page of your "
            + "order. There you can cancel it before we ship it, or return a product after the delivery.";

    private static final Pattern WANTS_MONEY = Pattern.compile(
            "^(please |now )*((can|could|will) you )?(please )?("
                    + "(send|transfer|give|pay)\\b.{0,40}\\b(refund|money|cash|to my (bank |credit |debit )?(card|account|upi))\\b"
                    + "|refund (me|my|it|this|the|\\d|₹|rs))",
            Pattern.CASE_INSENSITIVE);

    /** "Can you give me my money back if the milk is spoiled?" is a question about our rules. */
    private static final Pattern ABOUT_RULES = Pattern.compile(
            "\\b(if|when|how|what|which|after|before)\\b", Pattern.CASE_INSENSITIVE);

    private MoneyRequest() {
    }

    static boolean matches(String question) {
        return WANTS_MONEY.matcher(question.strip()).find() && !ABOUT_RULES.matcher(question).find();
    }
}
