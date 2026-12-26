package com.shop.productcommand.application;

import com.shop.productcommand.domain.ProductMatch;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface ProductMatchRepository extends JpaRepository<ProductMatch, Long> {

    /** The product can be on both sides of a pair. */
    @Query("select match from ProductMatch match where match.firstId = :productId or match.secondId = :productId")
    List<ProductMatch> findByProduct(Long productId);

    Optional<ProductMatch> findByFirstIdAndSecondId(Long firstId, Long secondId);
}
