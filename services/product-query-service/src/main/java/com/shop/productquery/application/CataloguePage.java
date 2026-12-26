package com.shop.productquery.application;

import com.shop.productquery.domain.ProductDocument;

import java.util.List;

/**
 * One page of products.
 * onlySimilar: no product has the words of the customer. These are only close to the meaning.
 * limited: Elasticsearch is down, so this is the simple list from MySQL.
 */
public record CataloguePage(List<ProductDocument> products, long total, boolean onlySimilar, boolean limited) {
}
