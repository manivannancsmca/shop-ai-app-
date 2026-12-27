package com.shop.productquery.application;

import com.shop.events.ProductEvent;
import com.shop.productquery.domain.ProductDocument;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.stereotype.Service;

import java.util.Optional;

/**
 * Keeps the Elasticsearch copy up to date.
 * "synchronized": the Kafka listener and EmbeddingJob never change a product at the same moment.
 */
@Service
public class ProductIndexService {

    private static final Logger log = LoggerFactory.getLogger(ProductIndexService.class);

    private final ProductDocumentRepository repository;
    private final ProductIndexSetup indexSetup;

    public ProductIndexService(ProductDocumentRepository repository, ProductIndexSetup indexSetup) {
        this.repository = repository;
        this.indexSetup = indexSetup;
    }

    /**
     * Kafka can deliver the same event twice. We compare version numbers and
     * skip an event that is not newer, so a repeated event does no harm.
     */
    public synchronized void apply(ProductEvent event) {
        if (!indexSetup.isReady()) {
            // KafkaErrorConfig knows this exception: the event waits, and nothing is lost
            throw new DataAccessResourceFailureException("The search index is not ready yet");
        }
        Optional<ProductDocument> existing = repository.findById(event.getProductId());
        if (existing.isPresent() && existing.get().productVersion() >= event.getVersion()) {
            log.info("Skipped old {} for product {} version {}",
                    event.getEventType(), event.getProductId(), event.getVersion());
            return;
        }

        // A retired product is also saved, with status RETIRED. Searches show only PUBLISHED.
        repository.save(new ProductDocument(
                event.getProductId(),
                event.getVersion(),
                event.getSku(),
                event.getName(),
                event.getDescription(),
                event.getBrand(),
                event.getCategory(),
                event.getPrice(),
                event.getCurrency(),
                event.getStatus(),
                event.getAttributes(),
                event.getPhotoId(),
                null)); // EmbeddingJob makes it. Kafka must not wait for the AI model
        log.info("Saved {} for product {} version {}", event.getEventType(), event.getProductId(), event.getVersion());
    }

    /** Between reading and saving, a new event can arrive. Then we do nothing, and the job finds the new version. */
    public synchronized void saveEmbedding(ProductDocument product, float[] embedding) {
        repository.findById(product.id())
                .filter(now -> now.productVersion().equals(product.productVersion()))
                .ifPresent(now -> repository.save(now.withEmbedding(embedding)));
    }
}
