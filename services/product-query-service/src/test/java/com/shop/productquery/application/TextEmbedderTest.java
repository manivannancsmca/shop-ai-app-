package com.shop.productquery.application;

import org.junit.jupiter.api.Test;
import org.springframework.ai.embedding.EmbeddingModel;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TextEmbedderTest {

    private final EmbeddingModel model = mock(EmbeddingModel.class);
    private final TextEmbedder embedder = new TextEmbedder(model);

    @Test
    void tellsTheModelWhatKindOfTextItIs() {
        when(model.embed("search_query: light laptop")).thenReturn(new float[]{1, 2});

        assertArrayEquals(new float[]{1, 2}, embedder.embedQuestion("light laptop"));
    }

    @Test
    void afterAnErrorItDoesNotAskAgainAtOnce() {
        when(model.embed(anyString())).thenThrow(new IllegalStateException("Ollama is down"));

        assertNull(embedder.embedQuestion("first customer"));
        assertNull(embedder.embedQuestion("second customer"));

        verify(model, times(1)).embed(anyString());
    }
}
