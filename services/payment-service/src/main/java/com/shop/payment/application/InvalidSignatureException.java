package com.shop.payment.application;

/** A webhook did not come from our provider. The API returns 401 Unauthorized. */
public class InvalidSignatureException extends RuntimeException {

    public InvalidSignatureException(String message) {
        super(message);
    }
}
