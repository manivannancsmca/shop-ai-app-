package com.shop.notification.application;

/** The checkouts of the last minutes. "failed" are errors of our shop, and not "sold out". */
public record Checkouts(int total, int failed) {
}
