package com.shop.inventory.api;

import java.util.List;

public record StockPageResponse(List<StockResponse> stock, int page, int size, long total) {
}
