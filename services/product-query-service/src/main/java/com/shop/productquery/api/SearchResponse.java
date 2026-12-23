package com.shop.productquery.api;

import java.util.List;

public record SearchResponse(List<ProductResponse> products, int page, int size, long total) {
}
