package com.shop.governance.application;

import com.shop.governance.domain.PickedAnswer;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;

public interface PickedAnswerRepository extends JpaRepository<PickedAnswer, String> {

    Page<PickedAnswer> findByGoodIsNull(Pageable page);

    Page<PickedAnswer> findByGood(boolean good, Pageable page);

    long countByGood(boolean good);

    @Modifying
    @Query("delete from PickedAnswer a where a.occurredAt < :time")
    int deleteOlderThan(Instant time);
}
