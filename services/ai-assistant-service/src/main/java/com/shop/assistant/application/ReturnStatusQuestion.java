package com.shop.assistant.application;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * "Where is my return?" asks for the real return of this customer. "How long does a return take?" asks for our rules.
 * returnNumber and orderNumber are null if the customer wrote none.
 */
record ReturnStatusQuestion(String returnNumber, String orderNumber, boolean asksForAll) {

    private static final Pattern RETURN_NUMBER = Pattern.compile("\\bR-\\d{1,18}\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern ORDER_NUMBER = Pattern.compile("\\bKD-\\d{1,18}\\b", Pattern.CASE_INSENSITIVE);

    /** Also "my last return" and "my returned rice", but not "my return label". */
    private static final Pattern MY_RETURN = Pattern.compile(
            "\\bmy (\\w+ )?(returns?|returned \\w+)\\b(?! (period|window|time|policy|rights?|label|address|form)\\b)",
            Pattern.CASE_INSENSITIVE);

    private static final Pattern ALL_RETURNS = Pattern.compile("\\bmy (\\w+ )?returns\\b", Pattern.CASE_INSENSITIVE);

    /** "How do I send my return?" and "Do I pay for my return?" But "When do I get the money for my return?" is about the status. */
    private static final Pattern ABOUT_RULES = Pattern.compile(
            "\\b(can|could|may|must|should) i\\b|^(and )?do i\\b|\\b(where|what|how|why) do i\\b"
                    + "|\\bhow (can|does|long|much|many|fast)\\b|\\b(have to|cancel|if|who|free|cost)\\b",
            Pattern.CASE_INSENSITIVE);

    /** Returns null if the question is not about a return of this customer. */
    static ReturnStatusQuestion find(String text) {
        String question = text.replaceAll("(?i)\\b(retrun|reutrn|retun|retrn|returm)(s|ed)?\\b", "return$2");
        String returnNumber = findFirst(RETURN_NUMBER, question);
        if (returnNumber == null && !MY_RETURN.matcher(question).find() || ABOUT_RULES.matcher(question).find()) {
            return null;
        }
        return new ReturnStatusQuestion(returnNumber, findFirst(ORDER_NUMBER, question),
                ALL_RETURNS.matcher(question).find());
    }

    private static String findFirst(Pattern pattern, String question) {
        Matcher matcher = pattern.matcher(question);
        return matcher.find() ? matcher.group().toUpperCase() : null;
    }
}
