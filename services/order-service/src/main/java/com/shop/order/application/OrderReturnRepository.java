package com.shop.order.application;

import com.shop.order.domain.OrderReturn;
import com.shop.order.domain.ReturnStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;

public interface OrderReturnRepository extends JpaRepository<OrderReturn, Long>, JpaSpecificationExecutor<OrderReturn> {

    List<OrderReturn> findByOrderIdOrderById(Long orderId);

    Optional<OrderReturn> findByIdAndOrderIdAndCustomerId(Long id, Long orderId, String customerId);

    boolean existsByOrderIdAndProductId(Long orderId, Long productId);

    List<OrderReturn> findByCustomerId(String customerId);

    long countByCustomerIdAndStatusNotIn(String customerId, List<ReturnStatus> statuses);
}
