package com.shop.productcommand.application;

import org.springframework.data.domain.Sort;

/** How the customer wants to see the reviews of a product. With the same stars, the newest review comes first. */
public enum ReviewSort {
    NEWEST_FIRST(Sort.by("updatedAt", "id").descending()),
    BEST_FIRST(Sort.by("rating").descending().and(NEWEST_FIRST.sort)),
    WORST_FIRST(Sort.by("rating").ascending().and(NEWEST_FIRST.sort));

    private final Sort sort;

    ReviewSort(Sort sort) {
        this.sort = sort;
    }

    public Sort toSort() {
        return sort;
    }
}
