package com.shop.rag.application;

import com.shop.rag.domain.Chunk;
import com.shop.rag.domain.Document;
import com.shop.rag.domain.DocumentVersion;
import com.shop.rag.domain.Section;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Brings published documents to the search, and takes the others out.
 * If Ollama or Elasticsearch is down, nothing is lost: the job finds the same document again the next time.
 */
@Component
public class IndexJob {

    private static final Logger log = LoggerFactory.getLogger(IndexJob.class);

    private final DocumentRepository documentRepository;
    private final DocumentVersionRepository versionRepository;
    private final ChunkRepository chunkRepository;
    private final TextEmbedder textEmbedder;

    public IndexJob(DocumentRepository documentRepository, DocumentVersionRepository versionRepository,
                    ChunkRepository chunkRepository, TextEmbedder textEmbedder) {
        this.documentRepository = documentRepository;
        this.versionRepository = versionRepository;
        this.chunkRepository = chunkRepository;
        this.textEmbedder = textEmbedder;
    }

    @Scheduled(fixedDelayString = "5s")
    public void updateSearch() {
        for (Document document : documentRepository.findNotIndexed()) {
            try {
                if (document.isPublished()) {
                    index(document);
                } else {
                    chunkRepository.deleteByDocumentId(document.getId());
                }
                document.markIndexed();
                documentRepository.save(document);
                log.info("The search is up to date for document {}, version {}",
                        document.getId(), document.getPublishedVersion());
            } catch (RuntimeException exception) {
                log.warn("Document {} is not in the search yet. We try again. Problem: {}",
                        document.getId(), exception.getMessage());
            }
        }
    }

    private void index(Document document) {
        DocumentVersion version = versionRepository.findByDocumentIdAndVersion(
                document.getId(), document.getPublishedVersion());

        // 1. Cut the text into parts
        List<Section> parts = new ArrayList<>();
        for (Section section : TextSplitter.splitIntoSections(version.getText())) {
            for (String text : TextSplitter.splitLongText(section.text())) {
                parts.add(new Section(section.title(), text));
            }
        }

        // 2. Make a vector for each part. The titles help: "10 days" alone does not say what it is about
        List<String> texts = parts.stream()
                .map(part -> version.getTitle() + ". " + part.title() + "\n" + part.text())
                .toList();
        List<float[]> vectors = textEmbedder.embedDocuments(texts);

        // 3. Save the new parts first and then delete the old ones, so the search always finds something
        List<Chunk> chunks = new ArrayList<>();
        for (int i = 0; i < parts.size(); i++) {
            String id = document.getId() + "-" + version.getVersion() + "-" + i;
            chunks.add(new Chunk(id, document.getId(), version.getVersion(), version.getTitle(),
                    parts.get(i).title(), parts.get(i).text(), textEmbedder.getModelName(), vectors.get(i)));
        }
        chunkRepository.saveAll(chunks);
        chunkRepository.deleteByDocumentIdAndVersionNot(document.getId(), version.getVersion());
    }
}
