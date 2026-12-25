package com.shop.order.application;

import com.shop.order.domain.SagaEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SagaEventRepository extends JpaRepository<SagaEvent, String> {

    /** By the time in the services, because the events of two topics can arrive in the wrong order. */
    List<SagaEvent> findByOrderIdOrderByOccurredAtAscSavedAtAsc(Long orderId);
}
