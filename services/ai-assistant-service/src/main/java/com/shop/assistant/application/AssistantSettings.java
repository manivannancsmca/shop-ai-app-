package com.shop.assistant.application;

/** What the admin decided. assistantOn is also false if the money for today is used. */
public record AssistantSettings(boolean assistantOn, boolean ordersOn, boolean reviewsOn, boolean buyingOn,
                                long tokensPerCustomer) {
}
