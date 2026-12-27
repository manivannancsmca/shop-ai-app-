package com.shop.order.application;

import java.util.List;

/**
 * What we need from product-command-service.
 * It is an interface, so QuoteService does not know about HTTP, and a test can use a fake one.
 */
public interface ProductClient {

    /** Returns only the products that can be sold now. */
    List<ProductInfo> getProducts(List<Long> productIds);

    /** The names of all categories, for example "Bakery". */
    List<String> getCategoryNames();
}
