package com.shop.assistant.application;

import java.time.Duration;

/**
 * The text is null if the model did not finish in time.
 * promptVersion is the name of the file with our instructions, for example "products-v4".
 */
public record ModelResult(String text, String promptVersion, long inputTokens, long outputTokens, int rounds,
                          Duration duration) {

    public long usedTokens() {
        return inputTokens + outputTokens;
    }
}
