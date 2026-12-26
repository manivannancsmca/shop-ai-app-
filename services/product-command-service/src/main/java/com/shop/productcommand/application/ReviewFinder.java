package com.shop.productcommand.application;

import com.shop.productcommand.domain.ReviewStatus;

/** The fast search in the review list of the admin. */
public interface ReviewFinder {

    /**
     * Finds the ids of one page, usually the newest first. Every word must be in the text, or in the name or SKU of the
     * product. A part of a word is enough. An empty text finds every review. A null status means every status.
     * The only column for the order is "updatedAt".
     */
    Found<Long> find(String text, ReviewStatus status, ListOptions options, int page, int size);

    /** Call this for a new or changed review. Without it, the search does not know the new words. */
    void updateReview(Long id, byte[] searchText);

    /** Call this for the first review of a product, and after the product got a new name. */
    void updateProduct(Long id, byte[] searchText);
}
