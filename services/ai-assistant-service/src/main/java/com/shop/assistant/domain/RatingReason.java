package com.shop.assistant.domain;

/** Why an answer was not helpful. We have no free text here, because customers could write personal data. */
public enum RatingReason {
    WRONG,     // "It is wrong"
    OFF_TOPIC, // "It does not answer my question"
    UNSAFE     // "It is rude or dangerous"
}
