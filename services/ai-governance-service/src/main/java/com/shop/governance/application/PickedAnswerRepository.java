package com.shop.governance.application;

import com.shop.governance.domain.PickedAnswer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;

public interface PickedAnswerRepository extends JpaRepository<PickedAnswer, String>, JpaSpecificationExecutor<PickedAnswer> {

    long countByGood(boolean good);

    @Modifying
    @Query("delete from PickedAnswer a where a.occurredAt < :time")
    int deleteOlderThan(Instant time);
}
