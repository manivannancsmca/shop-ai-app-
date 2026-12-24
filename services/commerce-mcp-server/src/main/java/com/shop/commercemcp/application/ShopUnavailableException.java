package com.shop.commercemcp.application;

/** Another service did not answer. The caller sees the message, so it must not have internal details. */
public class ShopUnavailableException extends RuntimeException {

    public ShopUnavailableException(String message) {
        super(message);
    }
}
