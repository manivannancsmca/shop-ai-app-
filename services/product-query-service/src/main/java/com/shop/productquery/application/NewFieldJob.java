package com.shop.productquery.application;

import com.shop.productquery.domain.ProductDocument;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.data.elasticsearch.client.elc.NativeQuery;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.query.UpdateQuery;
import org.springframework.stereotype.Component;

/**
 * "name.words" is new. Elasticsearch fills a new field only when a product is saved, so old products do not have it.
 * Once after the start, we ask Elasticsearch to save these products again. Next time there are none, and nothing happens.
 */
@Component
public class NewFieldJob {

    private static final Logger log = LoggerFactory.getLogger(NewFieldJob.class);

    private final ElasticsearchOperations elasticsearch;

    public NewFieldJob(ElasticsearchOperations elasticsearch) {
        this.elasticsearch = elasticsearch;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void fillNameWords() {
        NativeQuery withoutField = NativeQuery.builder()
                .withQuery(q -> q.bool(b -> b.mustNot(n -> n.exists(e -> e.field("name.words")))))
                .build();
        // If an event changes a product at the same moment, that is fine: then it was saved again anyway
        UpdateQuery update = UpdateQuery.builder(withoutField).withAbortOnVersionConflict(false).build();

        Long updated = elasticsearch.updateByQuery(update, elasticsearch.getIndexCoordinatesFor(ProductDocument.class))
                .getUpdated();
        if (updated != null && updated > 0) {
            log.info("{} products can now be found with typing mistakes", updated);
        }
    }
}
