package com.shop.assistant.application;

import com.shop.assistant.domain.Evidence;

import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;

/**
 * "I used half of the rice. Can I send it back?" or "You sent me the wrong product. Can I return it?"
 * Our rules use other words: "opened" and "not the one you ordered". So the search did not find the right rule.
 * We add the words of our rules to the search, and the model gets only the rule that has these words.
 */
enum ReturnQuestion {

    USED("opened product"),
    WRONG_PRODUCT("return opened product, not the one you ordered");

    private static final Pattern WANTS_TO_RETURN = Pattern.compile(
            "\\b(return|refund|money back|(send|give|take|bring) (it|them|this|that|the \\w+) back)\\b",
            Pattern.CASE_INSENSITIVE);

    /** Not "I used a coupon" or "I tried to pay by card". */
    private static final Pattern USED_IT = Pattern.compile(
            "\\b(used|tried|tasted|ate|eaten|drank)\\b(?! to\\b)"
                    + "(?! (a |the |my |this |your )?(coupon|card|upi|code|voucher|account|app)\\b)",
            Pattern.CASE_INSENSITIVE);

    /** Not "My parcel was delivered to the wrong address". */
    private static final Pattern GOT_WRONG_PRODUCT = Pattern.compile(
            "\\b(sent|got|received|delivered|brought|gave me)\\b.{0,20}\\b(wrong|different) "
                    + "(?!(address|place|house|day|time|price|amount|city)\\b)"
                    + "|\\b(is|was) the wrong (product|item|one|pack)\\b"
                    + "|\\bnot (what|the one|the product) i ordered\\b",
            Pattern.CASE_INSENSITIVE);

    private final String wordsOfOurRule;

    ReturnQuestion(String wordsOfOurRule) {
        this.wordsOfOurRule = wordsOfOurRule;
    }

    /** Returns null for all other questions. "Who pays for the return?" needs another rule. */
    static ReturnQuestion find(String question) {
        if (!PermissionQuestion.matches(question)) {
            return null;
        }
        if (GOT_WRONG_PRODUCT.matcher(question).find()) {
            return WRONG_PRODUCT; // we take it back, also if it was used
        }
        return USED_IT.matcher(question).find() && WANTS_TO_RETURN.matcher(question).find() ? USED : null;
    }

    String addWordsTo(String question) {
        return question + " " + wordsOfOurRule;
    }

    /** The best part that has all our words. Empty if an admin wrote the rule in another way. */
    List<Evidence> keepRule(List<Evidence> evidence) {
        return evidence.stream()
                .filter(part -> Arrays.stream(wordsOfOurRule.split("\\W+")).allMatch(part.text().toLowerCase()::contains))
                .limit(1)
                .toList();
    }
}
