package com.shop.assistant.application;

import java.time.Duration;

/**
 * The text is null if the model did not finish in time.
 * promptVersion is the name of the file with our instructions, for example "products-v4".
 * stopped: the customer did not wait for the end. Then the tokens are only an estimate.
 */
public record ModelResult(String text, String promptVersion, long inputTokens, long outputTokens, int rounds,
                          Duration duration, boolean stopped) {

    public long usedTokens() {
        return inputTokens + outputTokens;
    }
}
