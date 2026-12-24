package com.shop.productcommand.application;

import com.shop.productcommand.domain.Review;
import com.shop.productcommand.domain.ReviewStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    Optional<Review> findByProductIdAndCustomerId(Long productId, String customerId);

    Page<Review> findByProductIdAndStatus(Long productId, ReviewStatus status, Pageable pageable);

    /** For the admin list. A null status means every status. */
    @Query("select r from Review r where :status is null or r.status = :status")
    Page<Review> findByStatus(ReviewStatus status, Pageable pageable);

    /** One row for each product that has reviews. */
    @Query("""
            select new com.shop.productcommand.application.RatingSummary(r.product.id, avg(r.rating), count(r))
            from Review r
            where r.product.id in :productIds and r.status = :status
            group by r.product.id
            """)
    List<RatingSummary> findRatings(List<Long> productIds, ReviewStatus status);
}
