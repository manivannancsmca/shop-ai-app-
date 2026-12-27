package com.shop.productquery.application;

import com.shop.productquery.domain.ProductDocument;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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
    private final ProductEventReader eventReader;
    // volatile: all threads see the new value at once
    private volatile boolean ready = false;
    private volatile boolean filling = false;

    public ProductIndexSetup(ElasticsearchOperations elasticsearch, ProductEventReader eventReader) {
        this.elasticsearch = elasticsearch;
        this.eventReader = eventReader;
    }

    /** If somebody saves a product before that, Elasticsearch guesses the types of the fields, and the search does not work. */
    public boolean isReady() {
        return ready;
    }

    /** True while a new index does not have all products yet. */
    public boolean isFilling() {
        return filling;
    }

    /** We look each time, because somebody can also delete the index while this service is running. */
    @Scheduled(fixedDelayString = "5s")
    public void prepareIndex() {
        try {
            IndexOperations index = elasticsearch.indexOps(ProductDocument.class);
            if (!index.exists()) {
                createAndFill(index);
            } else if (!ready) {
                index.putMapping();
                fillNewFields();
                ready = true;
                log.info("The search index for the products is ready");
                // Perhaps this service stopped while it was filling the index
                filling = !eventReader.hasReadAll();
            }
            if (filling && eventReader.hasReadAll()) {
                filling = false;
                log.info("The new search index has all products now");
            }
        } catch (RuntimeException exception) {
            log.warn("The search index is not ready. We try again in 5 seconds. Are Elasticsearch and Kafka running? Problem: {}",
                    exception.getMessage());
        }
    }

    /**
     * The first start, or the index got lost. All products are still in Kafka.
     * First Kafka and then the index: if we stop between these two steps, the next run does both again.
     */
    private void createAndFill(IndexOperations index) {
        ready = false; // the events wait until the index is there
        filling = true;
        eventReader.readAllAgain();
        index.createWithMapping();
        ready = true;
        log.info("Created the search index for the products. Now we read all product events again");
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
