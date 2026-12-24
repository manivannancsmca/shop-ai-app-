package com.shop.order.application;

import com.shop.order.domain.Order;
import com.shop.order.domain.OrderStatus;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** The questions of the sales report. It only reads, and it loads only the columns that the report needs. */
public interface SalesRepository extends Repository<Order, Long> {

    record OrderLine(String customerId, OrderStatus status, BigDecimal total, Instant placedAt) {
    }

    /** revenue: the price of the products, before a coupon. */
    record BestSeller(Long productId, String name, long quantity, BigDecimal revenue) {
    }

    /** from is included, to is not. */
    @Query("""
            select new com.shop.order.application.SalesRepository$OrderLine(o.customerId, o.status, o.total, o.placedAt)
            from Order o where o.placedAt >= :from and o.placedAt < :to""")
    List<OrderLine> findOrders(Instant from, Instant to);

    @Query("""
            select new com.shop.order.application.SalesRepository$BestSeller(
                i.productId, max(i.name), sum(i.quantity), sum(i.price * i.quantity))
            from Order o join o.items i
            where o.placedAt >= :from and o.placedAt < :to and o.status in :statuses
            group by i.productId
            order by sum(i.quantity) desc, i.productId""")
    List<BestSeller> findBestSellers(Instant from, Instant to, List<OrderStatus> statuses, Limit limit);

    /** The customers who bought something for the first time in these days. */
    @Query("""
            select o.customerId from Order o where o.status in :statuses
            group by o.customerId
            having min(o.placedAt) >= :from and min(o.placedAt) < :to""")
    List<String> findNewCustomers(Instant from, Instant to, List<OrderStatus> statuses);
}
