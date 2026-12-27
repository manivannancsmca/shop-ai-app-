package com.shop.productquery.application;

/** Kafka keeps all product events forever. So we can fill an empty search index with them. */
public interface ProductEventReader {

    /** From now on, all events arrive again, beginning with the oldest one. */
    void readAllAgain();

    /** True if no event is waiting. */
    boolean hasReadAll();
}
