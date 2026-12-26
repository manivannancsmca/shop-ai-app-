package com.shop.productcommand.application;

import java.util.List;

/**
 * One page of a search, the newest row first.
 * @param total with search words not more than 1000, because nobody reads more, and counting takes time
 * @param hasMore true: there are more rows than the total
 */
public record Found<T>(List<T> rows, int page, int size, long total, boolean hasMore) {

    /** The same page, but for example with the rows themselves and not only their ids. */
    public <R> Found<R> withRows(List<R> newRows) {
        return new Found<>(newRows, page, size, total, hasMore);
    }
}
