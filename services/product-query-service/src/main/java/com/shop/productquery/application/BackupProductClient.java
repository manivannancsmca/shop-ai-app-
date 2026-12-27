package com.shop.productquery.application;

import java.util.List;

/** Reads products from MySQL, over product-command-service. Except for the stars, we use it only when Elasticsearch is down. */
public interface BackupProductClient {

    /** At most 100 products, sorted by name. Both filters can be null. */
    List<BackupProduct> find(String text, String category);

    /** Throws NotFoundException if customers cannot see this product. */
    BackupProduct get(Long id);

    /** The ids of the products with at least so many stars. The reviews are only in MySQL, so we also need this when Elasticsearch works. */
    List<Long> findRatedProducts(int minRating);

    /** One entry for each product that has reviews. */
    List<ProductRating> getAllRatings();
}
