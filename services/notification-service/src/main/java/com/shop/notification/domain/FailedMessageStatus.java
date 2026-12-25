package com.shop.notification.domain;

public enum FailedMessageStatus {
    OPEN,    // an admin must decide
    RETRIED, // sent again. If it fails again, it comes back as a new failed message
    IGNORED  // the admin says that nobody needs it any more
}
