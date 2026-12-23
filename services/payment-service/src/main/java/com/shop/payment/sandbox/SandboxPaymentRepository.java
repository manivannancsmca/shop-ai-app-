package com.shop.payment.sandbox;

import org.springframework.data.jpa.repository.JpaRepository;

public interface SandboxPaymentRepository extends JpaRepository<SandboxPayment, String> {
}
