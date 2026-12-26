package com.shop.productcommand.api;

import java.util.List;

/** @param correctedText the words of the search without the typing mistake. Null if there was none */
public record ProductPageResponse(List<ProductResponse> products, int page, int size, long total, String correctedText) {
}
