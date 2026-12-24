package com.shop.order.application;

import com.shop.order.domain.Order;
import com.shop.order.domain.OrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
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

    // For admins. A filter that is null is not used
    @Query("""
            select o from Order o
            where (:status is null or o.status = :status)
              and (:customerId is null or o.customerId = :customerId)
            """)
    Page<Order> search(OrderStatus status, String customerId, Pageable pageable);

    Page<Order> findByCustomerId(String customerId, Pageable pageable);

    @Query("select o.id from Order o where o.status in :statuses and o.placedAt < :time order by o.id")
    List<Long> findIdsPlacedBefore(List<OrderStatus> statuses, Instant time);
}
