package com.shop.governance.application;

import com.shop.governance.domain.AnswerRating;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;

public interface AnswerRatingRepository extends JpaRepository<AnswerRating, String>, JpaSpecificationExecutor<AnswerRating> {

    long countByHelpfulAndOccurredAtGreaterThanEqual(boolean helpful, Instant start);

    @Modifying
    @Query("delete from AnswerRating r where r.occurredAt < :time")
    int deleteOlderThan(Instant time);
}
