package com.shop.order.application;

import com.shop.order.domain.Coupon;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.Optional;

public interface CouponRepository extends JpaRepository<Coupon, Long> {

    Optional<Coupon> findByCode(String code);

    boolean existsByCode(String code);

    /** For the admin list. A part of the code is enough, and an empty text finds every coupon. */
    Page<Coupon> findByCodeContainingIgnoreCaseAndLastDayBetween(
            String part, LocalDate from, LocalDate to, Pageable pageable);

    /** Two customers want the last use at the same moment: the second one waits here. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Coupon c where c.code = :code")
    Optional<Coupon> findAndLock(String code);
}
