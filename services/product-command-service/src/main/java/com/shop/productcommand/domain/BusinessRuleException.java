package com.shop.productcommand.domain;

/** Thrown when a request breaks a business rule. The API returns 409 Conflict. */
public class BusinessRuleException extends RuntimeException {

    private final String code;

    public BusinessRuleException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}
