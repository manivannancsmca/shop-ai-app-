package com.shop.assistant.application;

/** The admin switched the assistant off, or the money for today is used. The API returns 503. */
public class AssistantOffException extends RuntimeException {

    public AssistantOffException() {
        super("Ask Kadai is switched off at the moment. You can still use the search.");
    }
}
