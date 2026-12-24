package com.shop.commercemcp.application;

import com.shop.commercemcp.domain.Order;

import java.util.List;

/** customerToken is the token of the current call. order-service reads the customer id from it. */
public interface OrderClient {

    /** Newest first. */
    List<Order> findLastOrders(String customerToken);

    /** Empty if there is no such order, or if it belongs to somebody else. */
    List<Order> findOrder(String customerToken, long orderId);
}
