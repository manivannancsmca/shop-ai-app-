package com.shop.productcommand.application;

import com.shop.productcommand.domain.Review;
import com.shop.productcommand.domain.ReviewStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    Optional<Review> findByProductIdAndCustomerId(Long productId, String customerId);

    Page<Review> findByProductIdAndStatus(Long productId, ReviewStatus status, Pageable pageable);

    /** For the admin list. A null status means every status. */
    @Query("select r from Review r where :status is null or r.status = :status")
    Page<Review> findByStatus(ReviewStatus status, Pageable pageable);

    /** Null when there are no reviews. */
    @Query("select avg(r.rating) from Review r where r.product.id = :productId and r.status = :status")
    Double findAverageRating(Long productId, ReviewStatus status);
}
