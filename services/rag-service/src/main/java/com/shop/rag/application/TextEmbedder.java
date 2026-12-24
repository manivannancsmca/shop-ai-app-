package com.shop.rag.application;

import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Turns a text into a vector: a list of numbers for its meaning.
 * This model wants to know what kind of text it gets. That is why we write these words in front.
 */
@Component
public class TextEmbedder {

    private final EmbeddingModel embeddingModel;
    private final String modelName;

    public TextEmbedder(EmbeddingModel embeddingModel,
                        @Value("${spring.ai.ollama.embedding.model}") String modelName) {
        this.embeddingModel = embeddingModel;
        this.modelName = modelName;
    }

    public List<float[]> embedDocuments(List<String> texts) {
        return embeddingModel.embed(texts.stream().map(text -> "search_document: " + text).toList());
    }

    public float[] embedQuestion(String question) {
        return embeddingModel.embed("search_query: " + question);
    }

    public String getModelName() {
        return modelName;
    }
}
