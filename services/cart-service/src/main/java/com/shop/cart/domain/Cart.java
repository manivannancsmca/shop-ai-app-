package com.shop.cart.domain;

import java.math.BigDecimal;
import java.util.List;

public record Cart(List<CartItem> items) {

    /** Products that are no longer sold do not count. */
    public BigDecimal getTotal() {
        BigDecimal total = BigDecimal.ZERO;
        for (CartItem item : items) {
            if (item.canBeBought()) {
                total = total.add(item.price().multiply(BigDecimal.valueOf(item.quantity())));
            }
        }
        return total;
    }
}
