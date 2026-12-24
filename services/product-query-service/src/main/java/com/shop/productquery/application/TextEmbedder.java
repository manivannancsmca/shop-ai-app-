package com.shop.productquery.application;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

/**
 * Turns a text into a vector: a list of numbers for its meaning.
 * This model wants to know what kind of text it gets. That is why we write "search_..." in front.
 *
 * Ollama can be off. After an error we do not ask it for 30 seconds, so not every customer has to wait
 * for the same error. This is a small "circuit breaker".
 */
@Component
public class TextEmbedder {

    private static final Logger log = LoggerFactory.getLogger(TextEmbedder.class);
    private static final Duration PAUSE = Duration.ofSeconds(30);

    private final EmbeddingModel embeddingModel;
    private volatile Instant pauseUntil = Instant.MIN; // volatile: all threads see the new value at once

    public TextEmbedder(EmbeddingModel embeddingModel) {
        this.embeddingModel = embeddingModel;
    }

    /** Null if the model does not answer. */
    public float[] embedProduct(String text) {
        return embed("search_document: " + text);
    }

    /** Null if the model does not answer. */
    public float[] embedQuestion(String question) {
        return embed("search_query: " + question);
    }

    private float[] embed(String text) {
        if (Instant.now().isBefore(pauseUntil)) {
            return null;
        }
        try {
            return embeddingModel.embed(text);
        } catch (RuntimeException exception) {
            pauseUntil = Instant.now().plus(PAUSE);
            log.warn("No search by meaning for {} seconds. Is Ollama running? Problem: {}",
                    PAUSE.toSeconds(), exception.getMessage());
            return null;
        }
    }
}
