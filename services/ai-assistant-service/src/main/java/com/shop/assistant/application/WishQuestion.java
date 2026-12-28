package com.shop.assistant.application;

import java.util.regex.Pattern;

/**
 * "I need eggs for a cake" is a wish for a product. Our help texts cannot answer it, but they have the words
 * "fresh" and "pack" too. So the model read them first and said "I do not know that". This cost 6 to 12 seconds.
 */
final class WishQuestion {

    private static final Pattern WISH = Pattern.compile(
            "\\b(i (?:need|want)|i(?: would|'d) like|looking for|something (?:to|for)|which .+ (?:is|are) (?:good|best|better)"
                    + "|in (?:one|a|the|each) pack|how big (?:is|are))\\b", Pattern.CASE_INSENSITIVE);

    /** "I need my money for the bad eggs" is about our rules, and not a wish. */
    private static final Pattern PROBLEM = Pattern.compile(
            "\\b(return|refund|money|exchange|warrant|guarantee|repair|replace|broken|damaged|spoiled|expired|bad\\b|wrong"
                    + "|missing|late\\b|deliver|ship|parcel|courier|order|address|pay|upi|cash|card|bank|cancel|coupon"
                    + "|discount|invoice|tax|account|password|give|send|sent|back\\b)", Pattern.CASE_INSENSITIVE);

    private WishQuestion() {
    }

    /** A price limit is a wish too: "A snack under 100 rupees". */
    static boolean matches(String question) {
        String text = question.replace('’', '\'');
        return !PROBLEM.matcher(text).find() && (WISH.matcher(text).find() || PriceLimit.find(text) != null);
    }
}
