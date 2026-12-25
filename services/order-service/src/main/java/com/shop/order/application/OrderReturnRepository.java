package com.shop.order.application;

import com.shop.order.domain.OrderReturn;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;

public interface OrderReturnRepository extends JpaRepository<OrderReturn, Long>, JpaSpecificationExecutor<OrderReturn> {

    List<OrderReturn> findByOrderIdOrderById(Long orderId);

    boolean existsByOrderIdAndProductId(Long orderId, Long productId);
}
