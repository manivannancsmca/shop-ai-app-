package com.shop.order.application;

import com.shop.order.domain.OrderReturn;
import com.shop.order.domain.ReturnStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface OrderReturnRepository extends JpaRepository<OrderReturn, Long>, JpaSpecificationExecutor<OrderReturn> {

    List<OrderReturn> findByOrderIdOrderById(Long orderId);

    Optional<OrderReturn> findByIdAndOrderIdAndCustomerId(Long id, Long orderId, String customerId);

    boolean existsByOrderIdAndProductId(Long orderId, Long productId);

    List<OrderReturn> findByCustomerId(String customerId);

    List<OrderReturn> findTop10ByCustomerIdOrderByIdDesc(String customerId);

    long countByCustomerIdAndStatusNotIn(String customerId, List<ReturnStatus> statuses);

    /** One line of the report about returns. */
    record ReturnedProduct(Long productId, String name, long returns, long pieces, long damagedPieces,
                           BigDecimal refundedMoney) {
    }

    /**
     * REFUNDED and REFUSED never change again, so updatedAt is the moment when it happened.
     * from is included, to is not.
     */
    @Query("""
            select new com.shop.order.application.OrderReturnRepository$ReturnedProduct(
                r.productId, max(r.productName), count(r), sum(r.quantity), sum(r.damagedQuantity), sum(r.refundAmount))
            from OrderReturn r
            where r.status = :status and r.updatedAt >= :from and r.updatedAt < :to
            group by r.productId
            order by sum(r.quantity) desc, r.productId""")
    List<ReturnedProduct> countProducts(ReturnStatus status, Instant from, Instant to);

    @Query("select count(r) from OrderReturn r where r.status = :status and r.updatedAt >= :from and r.updatedAt < :to")
    long countChanged(ReturnStatus status, Instant from, Instant to);

    @Query("select count(r) from OrderReturn r where r.requestedAt >= :from and r.requestedAt < :to")
    long countRequested(Instant from, Instant to);
}
