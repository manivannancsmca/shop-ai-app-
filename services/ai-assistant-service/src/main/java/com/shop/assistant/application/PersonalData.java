package com.shop.assistant.application;

/** The model does not need personal data. We hide it before we send or save a message. */
public final class PersonalData {

    private PersonalData() {
    }

    /** Hides email addresses, and long numbers such as phone and card numbers. */
    public static String hide(String text) {
        return text
                .replaceAll("[\\w.+-]+@[\\w-]+\\.[\\w.-]+", "[email]")
                .replaceAll("\\+?\\d(?:[ -]?\\d){9,}", "[number]");
    }

    /** For texts that an admin reads. With "KD-12", the admin could find the customer. */
    public static String hideOrderNumbers(String text) {
        return text.replaceAll("(?i)\\bKD-\\d+", "[order]");
    }
}
