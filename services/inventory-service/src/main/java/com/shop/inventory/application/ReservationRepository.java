package com.shop.inventory.application;

import com.shop.inventory.domain.Reservation;
import com.shop.inventory.domain.ReservationStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    List<Reservation> findByOrderIdAndStatusIn(Long orderId, List<ReservationStatus> statuses);

    /** The oldest orders first, because they should be packed first. */
    List<Reservation> findTop50ByProductIdAndStatusInOrderById(Long productId, List<ReservationStatus> statuses);
}
