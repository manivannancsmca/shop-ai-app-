package com.shop.order.application;

import com.shop.order.domain.Order;
import com.shop.order.domain.OrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long> {

    Optional<Order> findByQuoteId(String quoteId);

    boolean existsByCustomerIdAndIdempotencyKey(String customerId, String idempotencyKey);

    // Always search with the customer id, so a customer can never open another customer's order
    Optional<Order> findByIdAndCustomerId(Long id, String customerId);

    Optional<Order> findFirstByCustomerIdOrderByIdDesc(String customerId);

    /** How often a coupon was used. Orders with one of these statuses do not count. */
    long countByCouponCodeAndStatusNotIn(String couponCode, List<OrderStatus> statuses);

    boolean existsByCustomerIdAndCouponCodeAndStatusNotIn(String customerId, String couponCode,
                                                          List<OrderStatus> statuses);

    /** How many orders we bring in one window on one day. Orders with one of these statuses do not count. */
    long countByDeliveryWindowIdAndDeliveryDayAndStatusNotIn(Long windowId, LocalDate day, List<OrderStatus> statuses);

    @Query("""
            select new com.shop.order.application.BookedSlot(o.delivery.windowId, o.delivery.day, count(o))
            from Order o
            where o.delivery.day >= :firstDay and o.status not in :statuses
            group by o.delivery.windowId, o.delivery.day
            order by o.delivery.day, o.delivery.windowId
            """)
    List<BookedSlot> countDeliveriesFrom(LocalDate firstDay, List<OrderStatus> statuses);

    Page<Order> findByDeliveryWindowIdAndDeliveryDayAndStatusNotIn(Long windowId, LocalDate day,
                                                                   List<OrderStatus> statuses, Pageable pageable);

    // For admins. A filter that is null is not used
    @Query("""
            select o from Order o
            where (:status is null or o.status = :status)
              and (:customerId is null or o.customerId = :customerId)
              and (:start is null or o.placedAt >= :start)
              and (:end is null or o.placedAt < :end)
              and (:minTotal is null or o.total >= :minTotal)
              and (:maxTotal is null or o.total <= :maxTotal)
            """)
    Page<Order> search(OrderStatus status, String customerId, Instant start, Instant end,
                       BigDecimal minTotal, BigDecimal maxTotal, Pageable pageable);

    /**
     * Orders that wait for another service, and nothing changed since this time. The same rules as in
     * SagaHistoryService. A cancelled order is stuck if its items were reserved, but never came back.
     * The order that waits longest comes first. If two wait equally long, the older order comes first.
     */
    @Query("""
            select o from Order o
            where (select max(step.changedAt) from o.history step) < :time
              and (o.status in (OrderStatus.PLACED, OrderStatus.STOCK_RESERVED, OrderStatus.REFUND_PENDING)
                   or (o.status in (OrderStatus.CANCELLED, OrderStatus.REFUNDED)
                       and exists (select 1 from SagaEvent e
                                   where e.orderId = o.id and e.eventType = 'StockReserved')
                       and not exists (select 1 from SagaEvent e
                                       where e.orderId = o.id and e.eventType = 'StockReleased')))
            order by (select max(step.changedAt) from o.history step), o.id
            """)
    Page<Order> findStuck(Instant time, Pageable pageable);

    List<Order> findByIdInOrderByIdDesc(List<Long> ids);

    Page<Order> findByIdIn(List<Long> ids, Pageable pageable);

    Page<Order> findByCustomerId(String customerId, Pageable pageable);

    @Query("select o.id from Order o where o.status in :statuses and o.placedAt < :time order by o.id")
    List<Long> findIdsPlacedBefore(List<OrderStatus> statuses, Instant time);

    List<Order> findByCustomerId(String customerId);

    long countByCustomerIdAndStatusNotIn(String customerId, List<OrderStatus> statuses);
}
