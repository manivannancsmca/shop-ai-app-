package com.shop.cart.application;

import com.shop.cart.domain.ProductCopy;

public interface PriceDropSender {

    /** Tells the other services that a product on the wishlist of this customer is cheaper now. */
    void send(String customerId, ProductCopy before, ProductCopy now);
}
