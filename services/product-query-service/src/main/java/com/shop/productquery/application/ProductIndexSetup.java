package com.shop.productquery.application;

import com.shop.productquery.domain.ProductDocument;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.data.elasticsearch.client.elc.NativeQuery;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.IndexOperations;
import org.springframework.data.elasticsearch.core.query.UpdateQuery;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Creates the index for the products, or adds the new fields to an old index.
 * Spring can do this too, but then the whole service stops if Elasticsearch does not answer at the start.
 * Here we only try again. Until then, customers get the list from MySQL (see CatalogueService).
 */
@Component
public class ProductIndexSetup {

    private static final Logger log = LoggerFactory.getLogger(ProductIndexSetup.class);

    private final ElasticsearchOperations elasticsearch;
    private volatile boolean ready = false; // volatile: all threads see the new value at once

    public ProductIndexSetup(ElasticsearchOperations elasticsearch) {
        this.elasticsearch = elasticsearch;
    }

    /** If somebody saves a product before that, Elasticsearch guesses the types of the fields, and the search does not work. */
    public boolean isReady() {
        return ready;
    }

    /** After it worked once, there is nothing to do until the next start. */
    @Scheduled(fixedDelayString = "5s")
    public void prepareIndex() {
        if (ready) {
            return;
        }
        try {
            IndexOperations index = elasticsearch.indexOps(ProductDocument.class);
            if (index.exists()) {
                index.putMapping();
            } else {
                index.createWithMapping();
            }
            fillNewFields();
            ready = true;
            log.info("The search index for the products is ready");
        } catch (DataAccessException exception) {
            log.warn("The search index is not ready. We try again in 5 seconds. Is Elasticsearch running? Problem: {}",
                    exception.getMessage());
        }
    }

    /**
     * Elasticsearch fills a new field only when a product is saved, so old products do not have "name.typing".
     * We ask Elasticsearch to save these products again. Next time there are none, and nothing happens.
     */
    private void fillNewFields() {
        NativeQuery withoutField = NativeQuery.builder()
                .withQuery(q -> q.bool(b -> b.mustNot(n -> n.exists(e -> e.field("name.typing")))))
                .build();
        // If an event changes a product at the same moment, that is fine: then it was saved again anyway
        UpdateQuery update = UpdateQuery.builder(withoutField).withAbortOnVersionConflict(false).build();

        Long updated = elasticsearch.updateByQuery(update, elasticsearch.getIndexCoordinatesFor(ProductDocument.class))
                .getUpdated();
        if (updated != null && updated > 0) {
            log.info("The search box can now suggest {} more products", updated);
        }
    }
}
