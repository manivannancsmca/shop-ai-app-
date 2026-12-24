package com.shop.assistant.application;

/** Tells ai-governance-service what the model did. */
public interface UsagePublisher {

    /** feature: PRODUCTS, RULES, ORDERS or REVIEWS. */
    void publish(String customerId, String feature, ModelResult result);
}
