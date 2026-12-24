package com.shop.order.application;

import com.shop.order.domain.OrderReturn;
import com.shop.order.domain.ReturnStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OrderReturnRepository extends JpaRepository<OrderReturn, Long> {

    List<OrderReturn> findByOrderIdOrderById(Long orderId);

    boolean existsByOrderIdAndProductId(Long orderId, Long productId);

    Page<OrderReturn> findByStatus(ReturnStatus status, Pageable pageable);
}
