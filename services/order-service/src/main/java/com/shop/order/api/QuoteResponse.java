package com.shop.order.api;

import com.shop.order.domain.DeliveryAddress;
import com.shop.order.domain.OrderItem;
import com.shop.order.domain.Quote;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record QuoteResponse(
        String quoteId,
        List<OrderItem> items,
        DeliveryAddress address,
        String deliveryTime,
        String couponCode,
        BigDecimal discount,
        BigDecimal total,
        String currency,
        Instant expiresAt) {

    public static QuoteResponse from(Quote quote) {
        return new QuoteResponse(quote.getId(), quote.getItems(), quote.getAddress(),
                quote.getDelivery() == null ? null : quote.getDelivery().toText(),
                quote.getCouponCode(), quote.getDiscount(), quote.getTotal(), quote.getCurrency(), quote.getExpiresAt());
    }
}
