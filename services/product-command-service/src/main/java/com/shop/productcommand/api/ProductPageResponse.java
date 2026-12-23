package com.shop.productcommand.api;

import java.util.List;

public record ProductPageResponse(List<ProductResponse> products, int page, int size, long total) {
}
