package com.shop.rag.application;

import com.shop.rag.domain.Chunk;
import com.shop.rag.domain.Document;
import com.shop.rag.domain.DocumentVersion;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class IndexJobTest {

    private final DocumentRepository documents = mock(DocumentRepository.class);
    private final DocumentVersionRepository versions = mock(DocumentVersionRepository.class);
    private final ChunkRepository chunks = mock(ChunkRepository.class);
    private final TextEmbedder embedder = mock(TextEmbedder.class);
    private final IndexJob job = new IndexJob(documents, versions, chunks, embedder);

    private final Document document = new Document("Delivery");

    @BeforeEach
    void oneDocumentWaits() {
        when(documents.findNotIndexed()).thenReturn(List.of(document));
        when(versions.findByDocumentIdAndVersion(any(), anyInt()))
                .thenReturn(new DocumentVersion(document, "Hello\n## Cost\nFree."));
    }

    @Test
    @SuppressWarnings("unchecked")
    void savesOneChunkForEachSection() {
        document.publish(1);
        when(embedder.embedDocuments(List.of("Delivery. \nHello", "Delivery. Cost\nFree.")))
                .thenReturn(List.of(new float[]{1}, new float[]{2}));

        job.updateSearch();

        ArgumentCaptor<List<Chunk>> saved = ArgumentCaptor.forClass(List.class);
        verify(chunks).saveAll(saved.capture());
        assertEquals(List.of("", "Cost"), saved.getValue().stream().map(Chunk::section).toList());
        assertEquals(1, document.getIndexedVersion());
    }

    @Test
    void ifTheModelIsDownTheDocumentWaitsForTheNextTime() {
        document.publish(1);
        when(embedder.embedDocuments(any())).thenThrow(new IllegalStateException("Ollama is down"));

        job.updateSearch();

        verify(chunks, never()).saveAll(any());
        assertNull(document.getIndexedVersion());
    }

    @Test
    void anUnpublishedDocumentLeavesTheSearch() {
        job.updateSearch();

        verify(chunks).deleteByDocumentId(document.getId());
    }
}
