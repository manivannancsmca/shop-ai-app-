package com.shop.identity.application;

/** Asks order-service about the orders of a customer. */
public interface OrderClient {

    /** Orders and returns that are not finished: somebody still waits for a parcel or for money. */
    long countUnfinished(String customerId);
}
