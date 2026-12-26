package com.shop.assistant.application;

import java.util.regex.Pattern;

/** The model does not need personal data. We hide it before we send or save a message. */
public final class PersonalData {

    private static final String HIDDEN_PASSWORD = "[password]";

    /**
     * Hides everything up to the end of the sentence, because a password can have spaces.
     * "My password is wrong" and "My password is not working" have no password inside.
     */
    private static final Pattern PASSWORD = Pattern.compile(
            "\\b(my (\\w+ )?password (?:is|was|=)|my (\\w+ )?password:)\\s+"
                    + "(?!(not|wrong|incorrect|too|very|old|weak|never|no|expired|lost|gone|invalid)\\b)"
                    + "\\S.*?(?=[.?!,]?\\s*(\\R|$)|[.?!,]\\s)",
            Pattern.CASE_INSENSITIVE);

    private PersonalData() {
    }

    /** Hides passwords, email addresses, and long numbers such as phone and card numbers. */
    public static String hide(String text) {
        return PASSWORD.matcher(text).replaceAll("$1 " + HIDDEN_PASSWORD)
                .replaceAll("[\\w.+-]+@[\\w-]+\\.[\\w.-]+", "[email]")
                .replaceAll("\\+?\\d(?:[ -]?\\d){9,}", "[number]");
    }

    /** hidden is a text from hide(). */
    static boolean hadPassword(String hidden) {
        return hidden.contains(HIDDEN_PASSWORD);
    }

    /** For texts that an admin reads. With "KD-12", the admin could find the customer. */
    public static String hideOrderNumbers(String text) {
        return text.replaceAll("(?i)\\bKD-\\d+", "[order]");
    }
}
