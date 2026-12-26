package com.shop.notification.domain;

/** The problems we look for. "page" is the page of the admin area that helps. */
public enum AlertKind {
    STUCK_ORDERS("Orders are stuck", "/admin/orders?stuck=true"),
    PAID_TOO_LATE("A customer paid for a cancelled order", "/admin/orders"),
    WAITING_QUESTIONS("Customers wait for an answer", "/admin/support?status=OPEN"),
    FAILED_MESSAGES("Messages between the services failed", "/admin/failed-messages?status=OPEN"),
    APPLICATION_DOWN("An application of the shop is not running", "/admin/alerts"),
    AI_APPLICATION_DOWN("Ask Kadai is not running", "/admin/alerts"),
    CHECKOUT_ERRORS("Customers cannot check out", "/admin/orders"),
    WAITING_MESSAGES("Messages between the services wait too long", "/admin/alerts"),
    BACKUP_TOO_OLD("The backup of the shop does not work", "/admin/alerts"),
    AI_QUALITY("Ask Kadai gives worse answers", "/admin/ai-safety/tests"),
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
