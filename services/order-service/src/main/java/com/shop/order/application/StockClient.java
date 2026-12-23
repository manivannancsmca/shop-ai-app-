package com.shop.order.application;

import java.util.List;

/** What we need from inventory-service. */
public interface StockClient {

    List<StockInfo> getStock(List<Long> productIds);
}
