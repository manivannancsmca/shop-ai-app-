package com.shop.assistant.application;

import com.shop.assistant.domain.Order;
import com.shop.assistant.domain.OrderReturn;
import com.shop.assistant.domain.PreparedOrder;
import com.shop.assistant.domain.Product;
import com.shop.assistant.domain.ProductReviews;

import java.math.BigDecimal;
import java.util.List;

/**
 * The tools of commerce-mcp-server. It gets the customer from the token, so we never send a customer id.
 * The token of a guest is null. For a guest, only the tools about products and reviews work.
 */
public interface CommerceClient {

    /** text, category and maxPrice can be null. Then they are not used. */
    List<Product> findProducts(String customerToken, String text, String category, BigDecimal maxPrice);

    /** Products that our team connected with this one. */
    List<Product> findMatches(String customerToken, Long productId);

    /** The average rating and the newest reviews. The texts are from strangers, see ReviewFilter. */
    ProductReviews getReviews(String customerToken, Long productId);

    /** One order, or the last orders if orderNumber is null. Empty if this customer has no such order. */
    List<Order> getMyOrders(String customerToken, String orderNumber);

    /** The last 10 returns of this customer, the newest first. */
    List<OrderReturn> getMyReturns(String customerToken);

    /** This does not place the order. Only the customer can do that, on the website. */
    PreparedOrder prepareOrder(String customerToken, Long productId, int quantity);
}
