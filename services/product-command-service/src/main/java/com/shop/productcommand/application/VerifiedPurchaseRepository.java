package com.shop.productcommand.application;

import com.shop.productcommand.domain.VerifiedPurchase;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface VerifiedPurchaseRepository extends JpaRepository<VerifiedPurchase, Long> {

    boolean existsByCustomerIdAndProductId(String customerId, Long productId);

    @Modifying
    @Query("delete from VerifiedPurchase p where p.customerId = :customerId")
    void deleteByCustomer(String customerId);
}
