package com.shop.productquery.application;

import java.math.BigDecimal;
import java.util.List;

/**
 * What the customer chose next to the results. All of it is optional: null means that the filter is not used.
 *
 * @param onlyNew true: only the products that we added last, see ProductSearchService
 * @param productIds only these products, for example the ones with at least 4 stars. An empty list finds nothing
 */
public record SearchFilter(String category, List<String> brands, BigDecimal minPrice, BigDecimal maxPrice,
                           boolean onlyNew, List<Long> productIds) {

    public static SearchFilter onlyCategory(String category) {
        return new SearchFilter(category, null, null, null, false, null);
    }
}
