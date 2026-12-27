package com.shop.order.application;

import com.shop.order.application.OrderReturnRepository.ReturnedProduct;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * The returns of some days. requested: customers asked in these days. refused: we said no in these days.
 * All other numbers are about the returns that we refunded in these days.
 */
public record ReturnReport(
        LocalDate from,
        LocalDate to,
        String currency,
        long requested,
        long refused,
        long refunded,
        long pieces,
        long damagedPieces,
        BigDecimal refundedMoney,
        List<ReturnedProduct> products) {
}
