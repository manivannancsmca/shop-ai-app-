package com.shop.productquery.application;

import com.shop.events.ProductEvent;
import com.shop.productquery.domain.ProductDocument;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Optional;

/** Keeps the Elasticsearch copy up to date. */
@Service
public class ProductIndexService {

    private static final Logger log = LoggerFactory.getLogger(ProductIndexService.class);

    private final ProductDocumentRepository repository;

    public ProductIndexService(ProductDocumentRepository repository) {
        this.repository = repository;
    }

    /**
     * Kafka can deliver the same event twice. We compare version numbers and
     * skip an event that is not newer, so a repeated event does no harm.
     */
    public void apply(ProductEvent event) {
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
                event.getPhotoId()));
        log.info("Saved {} for product {} version {}", event.getEventType(), event.getProductId(), event.getVersion());
    }
}
