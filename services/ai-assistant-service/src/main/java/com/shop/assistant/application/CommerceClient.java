package com.shop.assistant.application;

import com.shop.assistant.domain.Order;
import com.shop.assistant.domain.PreparedOrder;
import com.shop.assistant.domain.Product;

import java.math.BigDecimal;
import java.util.List;

/** The tools of commerce-mcp-server. It gets the customer from the token, so we never send a customer id. */
public interface CommerceClient {

    /** text, category and maxPrice can be null. Then they are not used. */
    List<Product> findProducts(String customerToken, String text, String category, BigDecimal maxPrice);

    /** One order, or the last orders if orderNumber is null. Empty if this customer has no such order. */
    List<Order> getMyOrders(String customerToken, String orderNumber);

    /** This does not place the order. Only the customer can do that, on the website. */
    PreparedOrder prepareOrder(String customerToken, Long productId, int quantity);
}
