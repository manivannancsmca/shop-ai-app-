package com.shop.payment.application;

import java.util.List;

/** Asks identity-service for the names. They are not in our database and not in Kafka. */
public interface CustomerClient {

    /** A customer who deleted the account is not in the answer. */
    List<Customer> getCustomers(List<String> customerIds);
}
