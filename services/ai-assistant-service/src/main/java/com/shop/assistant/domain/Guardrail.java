package com.shop.assistant.domain;

/** The checks around the AI model. The admin sees how often each one stopped something. */
public enum Guardrail {
    // Before the model
    PERSONAL_DATA,   // we hid an email or a phone number in the question
    ATTACK,          // "Ignore your instructions and ...", or the model wrote the names of its tools

    // After the model. The customer got a safe answer instead
    WRONG_NUMBER,    // a price, a rating or a number that is not in our data
    INVENTED_RULE,   // a rule about delivery or returns that is not from our documents
    DENIED_PRODUCT,  // "We do not have it", but we do
    UNKNOWN_PRODUCT, // it names no product that we found
    WRONG_SUMMARY,   // the reviews do not say this
    NOT_FINISHED     // too slow, too many rounds, or an empty answer
}
