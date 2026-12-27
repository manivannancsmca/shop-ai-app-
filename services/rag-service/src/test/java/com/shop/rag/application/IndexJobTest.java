package com.shop.rag.application;

import com.shop.rag.domain.Chunk;
import com.shop.rag.domain.Document;
import com.shop.rag.domain.DocumentVersion;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.IndexOperations;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class IndexJobTest {

    private final DocumentRepository documents = mock(DocumentRepository.class);
    private final DocumentVersionRepository versions = mock(DocumentVersionRepository.class);
    private final ChunkRepository chunks = mock(ChunkRepository.class);
    private final TextEmbedder embedder = mock(TextEmbedder.class);
    private final ElasticsearchOperations elasticsearch = mock(ElasticsearchOperations.class);
    private final IndexOperations index = mock(IndexOperations.class);
    private final IndexJob job = new IndexJob(documents, versions, chunks, embedder, elasticsearch);

    private final Document document = new Document("Delivery");

    @BeforeEach
    void oneDocumentWaits() {
        when(elasticsearch.indexOps(Chunk.class)).thenReturn(index);
        when(index.exists()).thenReturn(true);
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

    @Test
    void aNewIndexGetsAllPublishedDocumentsAgain() {
        document.publish(1);
        document.markIndexed();
        when(index.exists()).thenReturn(false);
        when(documents.findAll()).thenReturn(List.of(document));
        when(documents.findNotIndexed()).thenReturn(List.of()); // here we check only the first part of the job

        job.updateSearch();

        assertNull(document.getIndexedVersion());
        InOrder order = inOrder(documents, index);
        order.verify(documents).save(document);
        order.verify(index).createWithMapping();
    }

    @Test
    void anOldIndexStaysAsItIs() {
        job.updateSearch();

        verify(documents, never()).findAll();
        verify(index, never()).createWithMapping();
    }

    @Test
    void withoutElasticsearchTheDocumentsWaitForTheIndex() {
        when(index.exists()).thenThrow(new DataAccessResourceFailureException("no answer")).thenReturn(false);

        job.updateSearch();
        verify(chunks, never()).deleteByDocumentId(any());

        job.updateSearch();
        verify(index).createWithMapping();
        verify(chunks).deleteByDocumentId(document.getId());
    }
}
