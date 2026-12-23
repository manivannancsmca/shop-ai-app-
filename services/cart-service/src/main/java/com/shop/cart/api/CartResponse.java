package com.shop.cart.api;

import com.shop.cart.domain.Cart;
import com.shop.cart.domain.CartItem;

import java.math.BigDecimal;
import java.util.List;

public record CartResponse(List<CartItem> items, BigDecimal total) {

    public static CartResponse from(Cart cart) {
        return new CartResponse(cart.items(), cart.getTotal());
    }
}
