package com.shop.assistant.domain;

/** One line of a chat. */
public record ChatMessage(boolean fromCustomer, String text) {
}
