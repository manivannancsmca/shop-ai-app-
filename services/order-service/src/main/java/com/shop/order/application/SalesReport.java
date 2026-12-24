package com.shop.order.application;

import com.shop.order.application.SalesRepository.BestSeller;
import com.shop.order.domain.OrderStatus;
import com.shop.order.domain.TrafficSource;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Everything for the dashboard of the admin.
 * previous has the numbers of the same number of days before, so the admin sees if the shop is growing.
 */
public record SalesReport(
        LocalDate from,
        LocalDate to,
        String currency,
        Totals totals,
        Totals previous,
        List<Day> days,
        Map<OrderStatus, Long> statuses,
        Map<TrafficSource, Long> sources,
        List<BestSeller> bestSellers) {

    /**
     * orders: all orders, also the cancelled ones. revenue, purchases and customers: only orders that are paid.
     * visits, productViews, cartVisits and purchases are the steps from a visit to a sale.
     */
    public record Totals(
            BigDecimal revenue,
            long orders,
            long purchases,
            BigDecimal averageOrder,
            long customers,
            long newCustomers,
            long visits,
            long productViews,
            long cartVisits) {
    }

    /** One point in the chart. */
    public record Day(LocalDate day, BigDecimal revenue, long orders, long purchases, long customers) {
    }
}
