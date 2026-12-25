package com.shop.governance.application;

import com.shop.governance.domain.GuardrailBlock;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.List;

public interface GuardrailBlockRepository extends JpaRepository<GuardrailBlock, String> {

    /** guardrail is null for all. */
    @Query("select b from GuardrailBlock b where :guardrail is null or b.guardrail = :guardrail")
    Page<GuardrailBlock> search(String guardrail, Pageable page);

    @Query("""
            select new com.shop.governance.application.GuardrailCount(b.guardrail, count(b))
            from GuardrailBlock b where b.occurredAt >= :start
            group by b.guardrail order by count(b) desc, b.guardrail""")
    List<GuardrailCount> countSince(Instant start);

    @Modifying
    @Query("delete from GuardrailBlock b where b.occurredAt < :time")
    int deleteOlderThan(Instant time);
}
