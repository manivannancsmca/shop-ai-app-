package com.shop.notification.application;

/** Asks the other services if they have a problem. */
public interface StatusClient {

    long countStuckOrders();

    /** 100 means that the AI money for today is used. */
    int getUsedAiPercent();

    /** For example "RULES,SAFETY". Empty if all answers are good enough. */
    String getWeakAiAreas();

    Checkouts countCheckouts();

    boolean isRunning(String url);
}
