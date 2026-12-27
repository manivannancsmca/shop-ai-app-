package com.shop.notification.application;

/**
 * A new message for a customer is in the database. LiveMessages shows it on the open pages of the customer.
 *
 * @param orderId null if the message is not about an order
 */
public record MessageSaved(String customerId, Long orderId, String title, String text) {
}
