package com.shop.notification.domain;

/** The problems we look for. "page" is the page of the admin area that helps. */
public enum AlertKind {
    STUCK_ORDERS("Orders are stuck", "/admin/orders?stuck=true"),
    WAITING_QUESTIONS("Customers wait for an answer", "/admin/support?status=OPEN"),
    FAILED_MESSAGES("Messages between the services failed", "/admin/failed-messages?status=OPEN"),
    AI_MONEY_50("Ask Kadai used half of its money for today", "/admin/ai"),
    AI_MONEY_80("Ask Kadai used 80% of its money for today", "/admin/ai"),
    AI_MONEY_100("Ask Kadai stopped, its money for today is used", "/admin/ai");

    private final String title;
    private final String page;

    AlertKind(String title, String page) {
        this.title = title;
        this.page = page;
    }

    public String getTitle() {
        return title;
    }

    public String getPage() {
        return page;
    }
}
