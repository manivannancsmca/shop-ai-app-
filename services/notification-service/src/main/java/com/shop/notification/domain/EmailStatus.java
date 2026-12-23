package com.shop.notification.domain;

public enum EmailStatus {
    WAITING, // EmailJob will send it
    SENT,
    FAILED   // we tried several times and gave up
}
