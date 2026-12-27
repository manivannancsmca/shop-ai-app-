package com.shop.payment.razorpay;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RazorpayOrderRepository extends JpaRepository<RazorpayOrder, String> {

    Optional<RazorpayOrder> findByRazorpayOrderId(String razorpayOrderId);
}
