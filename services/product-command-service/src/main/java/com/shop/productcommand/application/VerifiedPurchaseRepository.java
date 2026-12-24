package com.shop.productcommand.application;

import com.shop.productcommand.domain.VerifiedPurchase;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VerifiedPurchaseRepository extends JpaRepository<VerifiedPurchase, Long> {

    boolean existsByCustomerIdAndProductId(String customerId, Long productId);
}
