package com.shop.governance.api;

import com.shop.governance.application.Found;
import com.shop.governance.domain.GuardrailBlock;

import java.time.Instant;
import java.util.List;

/** hasMore: there are more rows than the total, because a search stops at 1000. */
public record BlockPageResponse(List<BlockResponse> blocks, int page, int size, long total, boolean hasMore) {

    public record BlockResponse(String id, Instant occurredAt, String guardrail, String question,
                                String blockedAnswer) {
    }

    public static BlockPageResponse from(Found<GuardrailBlock> result) {
        List<BlockResponse> blocks = result.rows().stream()
                .map(block -> new BlockResponse(block.getEventId(), block.getOccurredAt(), block.getGuardrail(),
                        block.getQuestion(), block.getBlockedAnswer()))
                .toList();
        return new BlockPageResponse(blocks, result.page(), result.size(), result.total(), result.hasMore());
    }
}
