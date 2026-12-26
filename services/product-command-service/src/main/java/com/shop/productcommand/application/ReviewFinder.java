package com.shop.productcommand.application;

import com.shop.productcommand.domain.ReviewStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/** The fast search in the review list of the admin. */
public interface ReviewFinder {

    /**
     * Finds the ids of one page, the newest first. Every word must be in the text, or in the name or SKU of the
     * product. A part of a word is enough. An empty text finds every review. A null status means every status.
     */
    Page<Long> find(String text, ReviewStatus status, Pageable page);
}
