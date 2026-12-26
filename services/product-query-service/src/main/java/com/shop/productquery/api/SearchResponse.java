package com.shop.productquery.api;

import java.util.List;

/**
 * onlySimilar: no product has the words of the customer, so the website says that these are only similar.
 * limited: the search engine is down, so this is only a simple list. The website says this too.
 */
public record SearchResponse(List<ProductResponse> products, int page, int size, long total, boolean onlySimilar,
                             boolean limited) {
}
