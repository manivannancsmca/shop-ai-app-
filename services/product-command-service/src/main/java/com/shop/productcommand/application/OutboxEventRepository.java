package com.shop.productcommand.application;

import com.shop.productcommand.domain.OutboxEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;

public interface OutboxEventRepository extends JpaRepository<OutboxEvent, String> {

    @Modifying
    @Query("delete from OutboxEvent e where e.createdAt < :time")
    int deleteOlderThan(Instant time);
}
