package com.shop.order.application;

import com.shop.order.domain.OrderStatus;

import java.util.List;

/** Finds the ids of orders by their words. The newest order comes first. */
public interface OrderFinder {

    /**
     * All words must be there. The beginning of a word is enough.
     * @param words from OrderWords.split, at least one
     * @param status null means every status
     * @param limit not more ids than this
     */
    List<Long> findByWords(List<String> words, OrderStatus status, int limit);

    List<Long> findByTrackingNumber(String trackingNumber, OrderStatus status, int limit);
}
