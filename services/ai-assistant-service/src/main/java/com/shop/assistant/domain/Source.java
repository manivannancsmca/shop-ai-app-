package com.shop.assistant.domain;

/** Where an answer comes from, with the original text. So the customer can always read what really applies. */
public record Source(Long documentId, String title, String section, String text) {

    public static Source from(Evidence evidence) {
        return new Source(evidence.documentId(), evidence.title(), evidence.section(), evidence.text());
    }
}
