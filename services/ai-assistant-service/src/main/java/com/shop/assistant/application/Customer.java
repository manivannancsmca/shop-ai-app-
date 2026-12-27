package com.shop.assistant.application;

/**
 * Who asks. We need the token to call other services for this customer. Never write it to the log.
 * A guest did not sign in, so there is no token. We know only the internet address, and count the questions with it.
 */
public record Customer(String id, String token, String guestAddress) {

    /** All guests have this id, also in the numbers for the admin. The random id of the chat keeps their chats apart. */
    private static final String GUEST = "guest";

    public Customer(String id, String token) {
        this(id, token, null);
    }

    public static Customer guest(String address) {
        return new Customer(GUEST, null, address);
    }

    public boolean isGuest() {
        return token == null;
    }
}
