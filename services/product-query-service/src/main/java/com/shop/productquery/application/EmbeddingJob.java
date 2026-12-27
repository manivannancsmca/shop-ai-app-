package com.shop.productquery.application;

import com.shop.productquery.domain.ProductDocument;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.elasticsearch.client.elc.NativeQuery;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Makes the vector for new and changed products. Until then, the search finds them only by words.
 * If Ollama is down, nothing is lost: the job finds the same products again the next time.
 */
@Component
public class EmbeddingJob {

    private static final int PRODUCTS_PER_RUN = 50;

    private final ElasticsearchOperations elasticsearch;
    private final ProductIndexService productIndexService;
    private final TextEmbedder textEmbedder;
    private final ProductIndexSetup indexSetup;

    public EmbeddingJob(ElasticsearchOperations elasticsearch, ProductIndexService productIndexService,
                        TextEmbedder textEmbedder, ProductIndexSetup indexSetup) {
        this.elasticsearch = elasticsearch;
        this.productIndexService = productIndexService;
        this.textEmbedder = textEmbedder;
        this.indexSetup = indexSetup;
    }

    @Scheduled(fixedDelayString = "5s")
    public void addMissingEmbeddings() {
        if (!indexSetup.isReady()) {
            return;
        }
        NativeQuery withoutEmbedding = NativeQuery.builder()
                .withQuery(q -> q.bool(b -> b
                        .filter(f -> f.term(t -> t.field("status").value("PUBLISHED")))
                        .mustNot(n -> n.exists(e -> e.field("embedding")))))
                .withPageable(PageRequest.of(0, PRODUCTS_PER_RUN))
                .build();

        for (SearchHit<ProductDocument> hit : elasticsearch.search(withoutEmbedding, ProductDocument.class)) {
            ProductDocument product = hit.getContent();
            float[] embedding = textEmbedder.embedProduct(product.textForMeaning());
            if (embedding == null) {
                return; // the model is not there, so the other products must wait too
            }
            productIndexService.saveEmbedding(product, embedding);
        }
    }
}
