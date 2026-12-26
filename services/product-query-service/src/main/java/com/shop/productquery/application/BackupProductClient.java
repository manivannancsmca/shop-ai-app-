package com.shop.productquery.application;

import java.util.List;

/** Reads products from MySQL, over product-command-service. We use it only when Elasticsearch is down. */
public interface BackupProductClient {

    /** At most 100 products, sorted by name. Both filters can be null. */
    List<BackupProduct> find(String text, String category);

    /** Throws NotFoundException if customers cannot see this product. */
    BackupProduct get(Long id);
}
