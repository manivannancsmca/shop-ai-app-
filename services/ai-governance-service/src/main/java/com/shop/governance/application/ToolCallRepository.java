package com.shop.governance.application;

import com.shop.governance.domain.ToolCall;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;

public interface ToolCallRepository extends JpaRepository<ToolCall, String> {

    /** A filter that is null finds all. */
    @Query("""
            select c from ToolCall c
            where (:result is null or c.result = :result)
            and (:customerId is null or c.customerId = :customerId)""")
    Page<ToolCall> search(String result, String customerId, Pageable page);

    @Modifying
    @Query("delete from ToolCall c where c.occurredAt < :time")
    int deleteOlderThan(Instant time);
}
