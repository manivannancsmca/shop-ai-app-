package com.shop.notification.application;

/**
 * @param done how many messages we changed with this click
 * @param left how many are still open, because one click changes only some of them
 */
public record ManyMessagesResult(int done, long left) {
}
