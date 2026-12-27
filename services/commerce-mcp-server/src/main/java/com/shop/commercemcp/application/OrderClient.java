package com.shop.commercemcp.application;

import com.shop.commercemcp.domain.Order;
import com.shop.commercemcp.domain.OrderReturn;
import com.shop.commercemcp.domain.PreparedOrder;

import java.util.List;

/** customerToken is the token of the current call. order-service reads the customer id from it. */
public interface OrderClient {

    /** Newest first. */
    List<Order> findLastOrders(String customerToken);

    /** Empty if there is no such order, or if it belongs to somebody else. */
    List<Order> findOrder(String customerToken, long orderId);

    /** The last 10 returns, the newest first. */
    List<OrderReturn> findLastReturns(String customerToken);

    /** Asks for the price and the stock, with the address of the customer's last order. */
    PreparedOrder prepareOrder(String customerToken, long productId, int quantity);
}
