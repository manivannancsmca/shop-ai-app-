package com.shop.assistant.application;

/** Who asks. We need the token to call other services for this customer. Never write it to the log. */
public record Customer(String id, String token) {
}
