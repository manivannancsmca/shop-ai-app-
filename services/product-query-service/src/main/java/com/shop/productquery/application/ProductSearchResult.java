package com.shop.productquery.application;

import com.shop.productquery.domain.ProductDocument;
import org.springframework.data.elasticsearch.core.SearchHits;

/** onlySimilar: no product has the words of the customer. These products are only close to the meaning. */
public record ProductSearchResult(SearchHits<ProductDocument> hits, boolean onlySimilar) {
}
