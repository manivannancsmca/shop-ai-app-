package com.shop.inventory.api;

import com.shop.inventory.domain.Reservation;

/** status is RESERVED (the order waits for the payment) or COMMITTED (the order is paid, but not shipped yet). */
public record ReservationResponse(Long orderId, int quantity, String status) {

    public static ReservationResponse from(Reservation reservation) {
        return new ReservationResponse(
                reservation.getOrderId(), reservation.getQuantity(), reservation.getStatus().name());
    }
}
