package com.shop.assistant.application;

/** The customer must wait. The API returns 429 Too Many Requests. */
public class LimitReachedException extends RuntimeException {

    private final String code;

    public LimitReachedException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}
