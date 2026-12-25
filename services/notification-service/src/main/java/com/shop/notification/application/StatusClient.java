package com.shop.notification.application;

/** Asks the other services if they have a problem. */
public interface StatusClient {

    long countStuckOrders();

    /** 100 means that the AI money for today is used. */
    int getUsedAiPercent();

    Checkouts countCheckouts();

    boolean isRunning(String url);
}
