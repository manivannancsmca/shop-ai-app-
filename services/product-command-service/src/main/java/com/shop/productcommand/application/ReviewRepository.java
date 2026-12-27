package com.shop.productcommand.application;

import com.shop.productcommand.domain.Review;
import com.shop.productcommand.domain.ReviewStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    Optional<Review> findByProductIdAndCustomerId(Long productId, String customerId);

    Page<Review> findByProductIdAndStatus(Long productId, ReviewStatus status, Pageable pageable);

    /** After a product got a new name. The version of the reviews stays the same, because nobody changed them. */
    @Modifying
    @Query("update Review r set r.productText = :productText where r.product.id = :productId")
    int changeProductText(Long productId, byte[] productText);

    /** One row for each product that has reviews. */
    @Query("""
            select new com.shop.productcommand.application.RatingSummary(r.product.id, avg(r.rating), count(r))
            from Review r
            where r.product.id in :productIds and r.status = :status
            group by r.product.id
            """)
    List<RatingSummary> findRatings(List<Long> productIds, ReviewStatus status);

    @Query("""
            select new com.shop.productcommand.application.RatingSummary(r.product.id, avg(r.rating), count(r))
            from Review r
            where r.status = :status
            group by r.product.id
            """)
    List<RatingSummary> findAllRatings(ReviewStatus status);

    List<Review> findByCustomerId(String customerId);
}
