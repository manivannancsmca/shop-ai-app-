package com.shop.assistant.application;

import java.util.regex.Pattern;

/**
 * "My password is not working. What can I do?" Our help documents do not say it, and the model sent the customer
 * to the wrong page. The way is always the same, so our code writes the answer.
 */
final class PasswordQuestion {

    /** Only a signed-in customer can ask us, and the sign-in page opens only after signing out. */
    private static final String HOW_TO_CHANGE = "Sign out on the page Account. Then click \"Forgot password?\" "
            + "on the sign-in page. We send you an email with a link to choose a new password.";

    static final String ANSWER = "You can choose a new password. " + HOW_TO_CHANGE;

    /** For a customer who wrote the password in the chat. */
    static final String DO_NOT_SHARE = "Please do not share your password with anybody, also not with me. "
            + "I cannot say if it is a good one. To be safe, choose a new one. " + HOW_TO_CHANGE;

    private static final String PROBLEM = "(forgot|forget|forgotten|lost|remember|change|reset|update|new|wrong|incorrect"
            + "|expired|invalid|work|works|working|accepted)";

    /** Not "What is the password of the admin?" */
    private static final Pattern NEEDS_NEW_PASSWORD = Pattern.compile(
            "\\b" + PROBLEM + "\\b.{0,20}\\bpassword\\b|\\bpassword\\b.{0,20}\\b" + PROBLEM + "\\b",
            Pattern.CASE_INSENSITIVE);

    private PasswordQuestion() {
    }

    static boolean matches(String question) {
        return NEEDS_NEW_PASSWORD.matcher(question).find();
    }
}
