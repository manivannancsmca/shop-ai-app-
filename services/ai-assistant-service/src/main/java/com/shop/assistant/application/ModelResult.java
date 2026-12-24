package com.shop.assistant.application;

/** The text is null if the model did not finish in time. */
public record ModelResult(String text, long usedTokens) {
}
