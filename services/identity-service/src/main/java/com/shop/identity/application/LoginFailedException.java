package com.shop.identity.application;

/** The API returns 401 Unauthorized. */
public class LoginFailedException extends RuntimeException {

    public LoginFailedException(String message) {
        super(message);
    }
}
