package com.shop.productquery.application;

import java.util.List;

/** What we need from inventory-service. */
public interface StockClient {

    /** The ids of all products that a customer can buy now. */
    List<Long> findProductsInStock();
}
