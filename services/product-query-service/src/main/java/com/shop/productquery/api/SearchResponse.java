package com.shop.productquery.api;

import java.util.List;

/** onlySimilar: no product has the words of the customer, so the website says that these are only similar. */
public record SearchResponse(List<ProductResponse> products, int page, int size, long total, boolean onlySimilar) {
}
