package com.shop.governance.application;

import com.shop.governance.domain.ToolCall;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;

public interface ToolCallRepository extends JpaRepository<ToolCall, String>, JpaSpecificationExecutor<ToolCall> {

    @Modifying
    @Query("delete from ToolCall c where c.occurredAt < :time")
    int deleteOlderThan(Instant time);
}
