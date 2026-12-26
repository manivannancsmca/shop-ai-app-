package com.shop.order.domain;

import jakarta.persistence.Embeddable;

import java.math.BigDecimal;
import java.util.List;

/** One line of a quote or an order. couponApplies: the coupon makes this product cheaper. */
@Embeddable
public record OrderItem(Long productId, String sku, String name, BigDecimal price, int quantity,
                        boolean couponApplies) {

    public BigDecimal lineTotal() {
        return price.multiply(BigDecimal.valueOf(quantity));
    }

    /** What the products of the coupon cost together, without the discount. */
    public static BigDecimal couponTotal(List<OrderItem> items) {
        BigDecimal total = BigDecimal.ZERO;
        for (OrderItem item : items) {
            if (item.couponApplies()) {
                total = total.add(item.lineTotal());
            }
        }
        return total;
    }
}
