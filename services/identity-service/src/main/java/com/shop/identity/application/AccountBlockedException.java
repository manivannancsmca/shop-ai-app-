package com.shop.identity.application;

/** An admin blocked this customer. The API returns 403 Forbidden. */
public class AccountBlockedException extends RuntimeException {

    public AccountBlockedException() {
        super("Your account is blocked. Please contact the shop.");
    }
}
